package org.openmarkov.inference.decompositionIntoSymmetricDANs;

import java.util.List;

import org.openmarkov.core.dt.DANDecisionTreeBranch;
import org.openmarkov.core.dt.DANDecisionTreeNode;
import org.openmarkov.core.dt.DecisionTreeBuilder;
import org.openmarkov.core.dt.DecisionTreeNode;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.InvalidStateException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.TablePotential;

public class DANDecisionTreeEvaluation extends DANEvaluation {
	private DecisionTreeNode decisionTree;

	public DecisionTreeNode getDecisionTree() {
		return decisionTree;
	}

	public DANDecisionTreeEvaluation(ProbNet probNet) throws NotEvaluableNetworkException {
		this(probNet, null, Integer.MAX_VALUE);
	}

	public DANDecisionTreeEvaluation(ProbNet probNet, int treeDepth) throws NotEvaluableNetworkException {
		this(probNet, null, treeDepth);
	}

	public DANDecisionTreeEvaluation(ProbNet dan, EvidenceCase evidenceCase, int treeDepth)
			throws NotEvaluableNetworkException {
		this(dan, evidenceCase, treeDepth, 0);
	}

	private DANDecisionTreeEvaluation(ProbNet dan, EvidenceCase evidenceCase, int maximumTreeDepth,
			int currentTreeDepth) throws NotEvaluableNetworkException {
		super(dan);
		List<Variable> alwaysObservedVariables;
		boolean thereAreDecisions = !dan.getNodes(NodeType.DECISION).isEmpty();

		if (thereAreDecisions) {
			alwaysObservedVariables = DANOperations.getAlwaysObservedVariables(dan, null, evidenceCase);
		} else {
			alwaysObservedVariables = DANOperations.getChanceVariablesNotInEvidence(dan, evidenceCase);
		}
		boolean maximumTreeDepthReached = (currentTreeDepth == maximumTreeDepth);
		if (maximumTreeDepthReached || (alwaysObservedVariables.isEmpty() && !thereAreDecisions)) {
			DANEvaluation evaluation;
			if (maximumTreeDepthReached) {
				evaluation = new DANConditionalSymmetricEvaluation(dan, null, evidenceCase);
			} else {// alwaysObservedVariables.isEmpty() && !thereAreDecisions
				evaluation = new DecompositionIntoSymmetricDANsEvaluation(dan, null, evidenceCase);
			}
			setProbabilityAndUtilityFromEvaluation(evaluation);
			// Create the structure of leaves in the DT with utility nodes
			Node svNode = DecisionTreeBuilder.getSuperValueNode(dan);
			decisionTree = new DecisionTreeNode(svNode);
		} else {
			// These three variables store the results of the recursive
			// invocations of the method
			int nextTreeDepth = currentTreeDepth + 1;
			if (!alwaysObservedVariables.isEmpty()) { // If O is not empty
				Variable x = DANOperations.selectVariableWithoutAncestorsInVariables(alwaysObservedVariables, dan);
				decisionTree = new DANDecisionTreeNode(x, dan);
				State[] states = x.getStates();
				for (State state : states) {
					ProbNet dan_x = DANOperations.instantiate(dan, x, state);
					DANDecisionTreeEvaluation auxEval = null;
					try {
						auxEval = new DANDecisionTreeEvaluation(dan_x,
								DANOperations.extendEvidenceCase(evidenceCase, x, state), maximumTreeDepth,
								nextTreeDepth);
					} catch (InvalidStateException | IncompatibleEvidenceException e) {
						e.printStackTrace();
					}
					storeChildEvaluationResultsAndUpdateDecisionTree(dan, x, state, auxEval);
				}
				conditionEliminateChanceAndSetProbabilityAndUtility(dan, x);
			} else {
				Variable rootDecision;
				// Get the decisions that can be made first
				List<Node> nextDecisions = DANOperations.getNextDecisions(dan);
				if (nextDecisions.size() == 1) { // If exactly one decision D can be made first
					rootDecision = nextDecisions.get(0).getVariable();
					decisionTree = new DANDecisionTreeNode(rootDecision, dan);
					for (State state : rootDecision.getStates()) {
						ProbNet dan_x = DANOperations.instantiate(dan, rootDecision, state);
						DANDecisionTreeEvaluation eval = new DANDecisionTreeEvaluation(dan_x, evidenceCase,
								maximumTreeDepth, nextTreeDepth);
						storeChildEvaluationResultsAndUpdateDecisionTree(dan_x, rootDecision, state, eval);
					}
				} else {// Several decisions can be made first
					rootDecision = DANOperations.createDummyVariableOfOrder(nextDecisions);
					Node orderDecisionNode = new Node(probNet, rootDecision, NodeType.DECISION);
					decisionTree = new DANDecisionTreeNode(orderDecisionNode, dan);
					// Prioritize each decision
					for (Node decision : nextDecisions) {
						ProbNet prioritizedDAN = DANOperations.prioritize(dan, decision);
						DANDecisionTreeEvaluation eval = new DANDecisionTreeEvaluation(prioritizedDAN, evidenceCase,
								maximumTreeDepth, nextTreeDepth);
						try {
							storeChildEvaluationResultsAndUpdateDecisionTree(prioritizedDAN, rootDecision,
									rootDecision.getState(decision.getName()), eval);
						} catch (InvalidStateException e) {
							e.printStackTrace();
						}
					}
				}
				conditionMaximizeAndSetProbabilityAndUtility(dan, rootDecision);
			}
		}
		try {
			decisionTree.setScenarioProbability(getOnlyValuePotential(this.getProbability()));
			decisionTree.setUtility(getOnlyValuePotential(this.getUtility()));
		} catch (IncompatibleEvidenceException | UnexpectedInferenceException e) {
			e.printStackTrace();
		}
	}

	private void storeChildEvaluationResultsAndUpdateDecisionTree(ProbNet dan, Variable x, State state, DANDecisionTreeEvaluation auxEval) {
		super.addResultsOfChildEvaluation(auxEval);
		addBranchAndChildToDecisionTree(dan, x, state, auxEval);
	}	

	private void addBranchAndChildToDecisionTree(ProbNet dan, Variable x, State state, DANDecisionTreeEvaluation auxEval) {
		DANDecisionTreeBranch treeBranch = new DANDecisionTreeBranch(dan, x, state);
		decisionTree.addChild(treeBranch);
		treeBranch.setChild(auxEval.getDecisionTree());
		try {
			treeBranch.setScenarioProbability(getOnlyValuePotential(auxEval.getProbability()));
			treeBranch.setUtility(getOnlyValuePotential(auxEval.getUtility()));
		} catch (IncompatibleEvidenceException | UnexpectedInferenceException e) {
			e.printStackTrace();
		}
	}
	
	
	private double getOnlyValuePotential(TablePotential potential){
		return potential.values[0];
	}
}

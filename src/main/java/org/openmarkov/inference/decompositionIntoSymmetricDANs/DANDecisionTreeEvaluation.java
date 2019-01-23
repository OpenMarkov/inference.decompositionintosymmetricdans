/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.decompositionIntoSymmetricDANs;

import org.openmarkov.core.dt.DecisionTreeBranch;
import org.openmarkov.core.dt.DecisionTreeBuilder;
import org.openmarkov.core.dt.DecisionTreeNode;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.InvalidStateException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.StrategyTree;
import org.openmarkov.core.model.network.potential.TablePotential;

import java.util.List;

public class DANDecisionTreeEvaluation extends DANEvaluation {
	private DecisionTreeNode decisionTree;
	private ProbNet probNet;
	private boolean computeDecisionTreeForGUI;
	
	public DANDecisionTreeEvaluation(ProbNet probNet) throws NotEvaluableNetworkException {
		this(probNet, false);
	}

	public DANDecisionTreeEvaluation(ProbNet probNet, boolean computeDecisionTreeForGUI) throws NotEvaluableNetworkException {
		this(probNet, null, Integer.MAX_VALUE, computeDecisionTreeForGUI);
	}

	public DANDecisionTreeEvaluation(ProbNet probNet, int treeDepth, boolean computeDecisionTreeForGUI) throws NotEvaluableNetworkException {
		this(probNet, null, treeDepth, computeDecisionTreeForGUI);
	}

	public DANDecisionTreeEvaluation(ProbNet dan, EvidenceCase evidenceCase, int treeDepth, boolean computeDecisionTreeForGUI)
			throws NotEvaluableNetworkException {
		this(dan, evidenceCase, treeDepth, 0, computeDecisionTreeForGUI);
	}

	public DANDecisionTreeEvaluation(ProbNet probNet, EvidenceCase evidenceCase) throws NotEvaluableNetworkException {
		this(probNet, evidenceCase, false);
	}
	
	public DANDecisionTreeEvaluation(ProbNet probNet, EvidenceCase evidenceCase, boolean computeDecisionTreeForGUI) throws NotEvaluableNetworkException {
		this(probNet, evidenceCase, Integer.MAX_VALUE, computeDecisionTreeForGUI);
	}
	

	private DANDecisionTreeEvaluation(ProbNet dan, EvidenceCase evidenceCase, int maximumTreeDepth,
			int currentTreeDepth, boolean computeDecisionTreeForGUI) throws NotEvaluableNetworkException {
		super(dan);
		List<Variable> alwaysObservedVariables;
		boolean thereAreDecisions = !dan.getNodes(NodeType.DECISION).isEmpty();

		this.computeDecisionTreeForGUI = computeDecisionTreeForGUI;
		if (thereAreDecisions) {
			alwaysObservedVariables = getAlwaysObservedVariables(dan, null, evidenceCase);
		} else {
			alwaysObservedVariables = DANOperations.getChanceVariablesNotInEvidence(dan, evidenceCase);
		}
		boolean maximumTreeDepthReached = (currentTreeDepth == maximumTreeDepth);
		if (maximumTreeDepthReached || (alwaysObservedVariables.isEmpty() && !thereAreDecisions)) {
			DANEvaluation evaluation;
			if (maximumTreeDepthReached) {
				evaluation = new DecompositionIntoSymmetricDANsEvaluation(dan, null, evidenceCase);
			} else {// alwaysObservedVariables.isEmpty() && !thereAreDecisions
				evaluation = new DANConditionalSymmetricEvaluation(dan, null, evidenceCase);
			}
			setProbabilityAndUtilityFromEvaluation(evaluation);
			// Create the structure of leaves in the DT with utility nodes
			Node svNode = DecisionTreeBuilder.getSuperValueNode(dan);
			if (computeDecisionTreeForGUI) {
				decisionTree = createDecisionTreeNode(dan, svNode,evidenceCase);
			}
		} else {
			int childTreeDepth = currentTreeDepth + 1;
			if (!alwaysObservedVariables.isEmpty()) { // If O is not empty
				Variable x = DANOperations.selectVariableWithoutAncestorsInVariables(alwaysObservedVariables, dan);
				if (computeDecisionTreeForGUI) {
					decisionTree = createDecisionTreeNode(dan, x,evidenceCase);
				}
				State[] states = x.getStates();
				for (State state : states) {
					ProbNet dan_x = DANOperations.instantiate(dan, x, state);
					try {
						childEvaluationDecisionTree(dan_x, DANOperations.extendEvidenceCase(evidenceCase, x, state),
								maximumTreeDepth, childTreeDepth, x, state);
					} catch (InvalidStateException | IncompatibleEvidenceException e) {
						e.printStackTrace();
					}
				}
				conditionEliminateChanceAndSetProbabilityAndUtility(dan, x);
			} else {
				Variable rootDecision;
				// Get the decisions that can be made first
				List<Node> nextDecisions = DANOperations.getNextDecisions(dan);
				if (nextDecisions.size() == 1) { // If exactly one decision D can be made first
					rootDecision = nextDecisions.get(0).getVariable();
					if (computeDecisionTreeForGUI) {
						decisionTree = createDecisionTreeNode(dan, rootDecision,evidenceCase);
					}
					for (State state : rootDecision.getStates()) {
						ProbNet dan_x = DANOperations.instantiate(dan, rootDecision, state);
						childEvaluationDecisionTree(dan_x, evidenceCase, maximumTreeDepth, childTreeDepth, rootDecision,
								state);
					}
				} else {// Several decisions can be made first
					rootDecision = DANOperations.createDummyVariableOfOrder(nextDecisions);
					Node orderDecisionNode = new Node(probNet, rootDecision, NodeType.DECISION);
					if (computeDecisionTreeForGUI) {
						decisionTree = createDecisionTreeNode(dan, orderDecisionNode,evidenceCase);
					}
					// Prioritize each decision
					for (Node decision : nextDecisions) {
						ProbNet prioritizedDAN = DANOperations.prioritize(dan, decision);
						try {
							childEvaluationDecisionTree(prioritizedDAN, evidenceCase, maximumTreeDepth, childTreeDepth,
									rootDecision, rootDecision.getState(decision.getName()));
						} catch (InvalidStateException e) {
							e.printStackTrace();
						}
					}
				}
				conditionMaximizeAndSetProbabilityAndUtility(dan, rootDecision);
			}
		}
		if (computeDecisionTreeForGUI) {
			try {
				decisionTree.setScenarioProbability(getOnlyValuePotential(this.getProbability()));
				decisionTree.setUtility(getOnlyValuePotential(this.getUtility()));
			} catch (IncompatibleEvidenceException | UnexpectedInferenceException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}
		}

	}

	private DecisionTreeNode createDecisionTreeNode(ProbNet dan, Variable rootDecision, EvidenceCase evidence) {
		setDANNameFromEvidence(dan,evidence);
		return new DecisionTreeNode(rootDecision, dan);
	}

	private void setDANNameFromEvidence(ProbNet dan, EvidenceCase evidence) {
		if (evidence != null) {
			List<Finding> findings = evidence.getFindings();
			int size = findings.size();
			if (size > 0) {
				Finding lastFinding = findings.get(size - 1);
				Variable variable = lastFinding.getVariable();
				String oldName = dan.getName();
				oldName = oldName.substring(0,oldName.length()-5);
				dan.setName(oldName + "-"+ replaceWhiteSpaces(variable.getName()) + "=" + replaceWhiteSpaces(variable.getStateName(lastFinding.getStateIndex()))+".pgmx");
			}
		}
	}

	private String replaceWhiteSpaces(String name) {
		return name.replaceAll("\\s","_");
	}

	private DecisionTreeNode createDecisionTreeNode(ProbNet dan, Node node, EvidenceCase evidence) {
		setDANNameFromEvidence(dan,evidence);
		return new DecisionTreeNode(node, dan);
	}

	public DecisionTreeNode getDecisionTree() {
		return decisionTree;
	}

	/**
	 * @param dan
	 * @param evidenceCase
	 * @param maximumTreeDepth
	 * @param childTreeDepth
	 * @param x
	 * @param state
	 * @throws NotEvaluableNetworkException This method (1) executes a recursive (child) evaluation with
	 *                                      parameters 'dan', 'evidenceCase, 'maximumTreeDepth' and
	 *                                      'childTreeDepth', (2) adds the results of the child
	 *                                      evaluation to the attributes of this object
	 *                                      'childrenProbability' and 'childrenUtility', and (3) adds a
	 *                                      branch to the decision tree
	 */
	private void childEvaluationDecisionTree(ProbNet dan, EvidenceCase evidenceCase, int maximumTreeDepth,
			int childTreeDepth, Variable x, State state) throws NotEvaluableNetworkException {
		DANDecisionTreeEvaluation auxEval = null;
		auxEval = new DANDecisionTreeEvaluation(dan, evidenceCase, maximumTreeDepth, childTreeDepth, computeDecisionTreeForGUI);
		addChildEvaluationResultsAndUpdateDecisionTree(auxEval, dan, x, state);
	}

	/**
	 * @param childEvaluation This method: (1) adds to 'childrenProbability' and
	 *                        'childrenUtility' the results of the child evaluation
	 *                        'childEvaluation'; and (2) updates the decision tree by adding a
	 *                        branch labeled with ('Variable' = 'state') and by setting the
	 *                        corresponding values of 'utility' and 'scenarioProbability".
	 * @param dan             ProbNet representing a Decision Analysis Network
	 * @param x               Variable
	 * @param state           State
	 */
	private void addChildEvaluationResultsAndUpdateDecisionTree(DANDecisionTreeEvaluation childEvaluation, ProbNet dan,
			Variable x, State state) {
		super.addResultsOfChildEvaluation(childEvaluation);
		if (computeDecisionTreeForGUI) {
			addBranchAndChildToDecisionTree(dan, x, state, childEvaluation);
		}
	}

	private void addBranchAndChildToDecisionTree(ProbNet dan, Variable x, State state,
			DANDecisionTreeEvaluation auxEval) {
		DecisionTreeBranch treeBranch = new DecisionTreeBranch(dan, x, state);
		decisionTree.addChild(treeBranch);
		treeBranch.setChild(auxEval.getDecisionTree());
		try {
			treeBranch.setScenarioProbability(getOnlyValuePotential(auxEval.getProbability()));
			treeBranch.setUtility(getOnlyValuePotential(auxEval.getUtility()));
		} catch (IncompatibleEvidenceException | UnexpectedInferenceException | NotEvaluableNetworkException e) {
			e.printStackTrace();
		}
	}

	private double getOnlyValuePotential(TablePotential potential) {
		return potential.getFirstValue();
	}

	public StrategyTree getOptimalStrategyTree()
			throws UnexpectedInferenceException, IncompatibleEvidenceException, NotEvaluableNetworkException {
		return null;
	}

	@Override public void setPreResolutionEvidence(EvidenceCase preresolutionEvidence) {

	}

	@Override public void setConditioningVariables(List<Variable> conditioningVariables) {

	}
}

package org.openmarkov.inference.decompositionIntoSymmetricDANs;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.openmarkov.core.dt.DecisionTreeElement;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.InvalidStateException;
import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;

public class DANDecisionTreeEvaluation extends DANEvaluation {
	private DecisionTreeElement decisionTree;

	public DANDecisionTreeEvaluation(ProbNet probNet) throws NotEvaluableNetworkException {
		this(probNet, null, Integer.MAX_VALUE);
		// TODO Auto-generated constructor stub
	}

	public DANDecisionTreeEvaluation(ProbNet probNet, int treeDepth) throws NotEvaluableNetworkException {
		this(probNet, null, treeDepth);
		// TODO Auto-generated constructor stub
	}

	public DANDecisionTreeEvaluation(ProbNet dan, EvidenceCase evidenceCase, int treeDepth)
			throws NotEvaluableNetworkException {
		this(dan, evidenceCase, treeDepth, 0);
	}

	private DANDecisionTreeEvaluation(ProbNet dan, EvidenceCase evidenceCase, int maximumTreeDepth, int currentTreeDepth)
			throws NotEvaluableNetworkException {
		super(dan);
		DANEvaluation evaluation;
		List<Variable> alwaysObservedVariables;
		boolean thereAreDecisionsWithoutEvi = thereAreDecisionsWithoutEvidence(dan, evidenceCase);
		
		if (thereAreDecisionsWithoutEvi){
			alwaysObservedVariables = DANOperations.getAlwaysObservedVariables(dan, null, evidenceCase);
		}
		else{
			alwaysObservedVariables = DANOperations.getChanceVariablesNotInEvidence(dan, evidenceCase);
		}		

		if ((currentTreeDepth == maximumTreeDepth)
				|| (alwaysObservedVariables.isEmpty() && !thereAreDecisionsWithoutEvi)) {
			evaluation = new DecompositionIntoSymmetricDANsEvaluation(dan, null, evidenceCase);
			setProbabilityAndUtilityFromEvaluation(evaluation);

		} else {
			List<TablePotential> probabilityPotentials = new ArrayList<>();
			List<TablePotential> utilityPotentials = new ArrayList<>();
			int nextTreeDepth = currentTreeDepth + 1;
			if (!alwaysObservedVariables.isEmpty()) { // If O is not empty
				Variable x = DANOperations.selectVariableWithoutAncestorsInVariables(alwaysObservedVariables, dan);

				for (State state : x.getStates()) {
					ProbNet dan_x = DANOperations.instantiate(dan, x, state);
					try {
						try {
							DANDecisionTreeEvaluation auxEval;
							auxEval = new DANDecisionTreeEvaluation(dan_x, DANOperations.extendEvidenceCase(
									evidenceCase, x, state), maximumTreeDepth, nextTreeDepth);
							probabilityPotentials.add(auxEval.getProbability());
							utilityPotentials.add(auxEval.getUtility());
						} catch (UnexpectedInferenceException | InvalidStateException e) {
							e.printStackTrace();
						}
					} catch (IncompatibleEvidenceException e) {
						e.printStackTrace();
					}
				}
				List<TablePotential> conditionedProbabilityPotentials = null;
				List<TablePotential> conditionedUtilityPotentials = null;
				try {
					conditionedProbabilityPotentials = DANOperations.conditionPotentials(probabilityPotentials, x);
					conditionedUtilityPotentials = DANOperations.conditionPotentials(utilityPotentials, x);
				} catch (NonProjectablePotentialException | WrongCriterionException e1) {
					e1.printStackTrace();
				}
				eliminateChanceVariable(x, conditionedProbabilityPotentials, conditionedUtilityPotentials);

			} else {
				Variable rootDecision;
				// List<DANEvaluationOutput> x_results;
				if (DANOperations.getNextDecisions(dan).size() == 1) { // If exactly one decision D can be made first
					Variable decisionVariable = DANOperations.getNextDecisions(dan).get(0).getVariable();
					for (State state : decisionVariable.getStates()) {
						ProbNet dan_x = DANOperations.instantiate(dan, decisionVariable, state);
						DANDecisionTreeEvaluation eval = null;
						try {
							eval = new DANDecisionTreeEvaluation(dan_x, DANOperations.extendEvidenceCase(evidenceCase,
									decisionVariable, state), maximumTreeDepth, nextTreeDepth);
						} catch (InvalidStateException | IncompatibleEvidenceException e) {
							e.printStackTrace();
						}
						try {
							probabilityPotentials.add(eval.getProbability());
							utilityPotentials.add(eval.getUtility());
						} catch (IncompatibleEvidenceException | UnexpectedInferenceException e) {
							e.printStackTrace();
						}
					}
					rootDecision = decisionVariable;
				} else {// Several decisions can be made first
					// Get the decisions that can be made first
					List<Node> candidateDecisions = DANOperations.getNextDecisions(dan);
					// Prioritize each decision
					for (Node decision : candidateDecisions) {
						ProbNet prioritizedDAN = DANOperations.prioritize(dan, decision.getVariable());
						DANDecisionTreeEvaluation eval;
						eval = new DANDecisionTreeEvaluation(prioritizedDAN, evidenceCase, maximumTreeDepth,
								nextTreeDepth);
						try {
							probabilityPotentials.add(eval.getProbability());
							utilityPotentials.add(eval.getUtility());
						} catch (IncompatibleEvidenceException | UnexpectedInferenceException e) {
							e.printStackTrace();
						}
					}
					rootDecision = DANOperations.createDummyVariableOfOrder(candidateDecisions);
				}
				setProbability(probabilityPotentials.get(0));
				List<TablePotential> conditionedUtilityPotentials = null;
				try {
					conditionedUtilityPotentials = DANOperations.conditionPotentials(utilityPotentials, rootDecision);
				} catch (NonProjectablePotentialException | WrongCriterionException e) {
					e.printStackTrace();
				}
				List<TablePotential> maxResult = DiscretePotentialOperations.maxOutVariable(rootDecision,
						conditionedUtilityPotentials);
				setUtility(DANOperations.getUtilityPotential(maxResult));
			}
		}
	}

	protected boolean thereAreDecisionsWithoutEvidence(ProbNet dan, EvidenceCase evidenceCase) {

		List<Node> decisions = dan.getNodes(NodeType.DECISION);

		if (evidenceCase != null) {
			for (Variable var : evidenceCase.getVariables()) {
				try {
					decisions.remove(dan.getNode(var.getName()));
				} catch (NodeNotFoundException e) {
					e.printStackTrace();
				}
			}
		}
		return decisions.size() > 0;
	}

}

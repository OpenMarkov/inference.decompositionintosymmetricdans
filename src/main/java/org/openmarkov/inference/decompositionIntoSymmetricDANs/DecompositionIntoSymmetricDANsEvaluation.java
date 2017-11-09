package org.openmarkov.inference.decompositionIntoSymmetricDANs;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.InvalidStateException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.model.network.*;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class DecompositionIntoSymmetricDANsEvaluation extends DANEvaluation {

	public DecompositionIntoSymmetricDANsEvaluation(ProbNet probNet) throws NotEvaluableNetworkException {
		this(probNet, null, null);
	}
	
	public DecompositionIntoSymmetricDANsEvaluation(ProbNet probNet, EvidenceCase evidence) throws NotEvaluableNetworkException {
		this(probNet,null,evidence);
	}

	//TODO: We have to decide how to give the conditioning variables to the method, as in this moment there is 
	//an attribute with that name in a superclass, but here we are assuming it is given as a parameter in the method.
	public DecompositionIntoSymmetricDANsEvaluation(ProbNet dan, List<Variable> conditioningVariablesList,
			EvidenceCase evidenceCase) throws NotEvaluableNetworkException {
		super(dan);
		List<Variable> alwaysObservedVariables = DANOperations.getAlwaysObservedVariables(dan, conditioningVariablesList,
				evidenceCase);
		
		List<Variable> asymmetricObservedVariables = DANOperations.getAsymmetricObservableVariables(dan);
		List<Variable> symmetricObservedVariables = new ArrayList<>();
		symmetricObservedVariables.addAll(alwaysObservedVariables);
		symmetricObservedVariables.removeAll(asymmetricObservedVariables);
		List<Variable> newConditioningVariablesList = DANOperations.join(conditioningVariablesList, symmetricObservedVariables);
		if (DANOperations.isSymmetric(dan, evidenceCase)) {
			DANConditionalSymmetricEvaluation evaluation = new DANConditionalSymmetricEvaluation(dan, newConditioningVariablesList, evidenceCase);
			setProbabilityAndUtilityFromEvaluation(evaluation);

		} else {
			List<TablePotential> probabilityPotentials = new ArrayList<>();
			List<TablePotential> utilityPotentials = new ArrayList<>();
			if (!asymmetricObservedVariables.isEmpty()) { // If O_A is not empty
				Variable x = DANOperations.selectVariableWithoutAncestorsInVariables(asymmetricObservedVariables,dan);

				for (State state : x.getStates()) {
					ProbNet dan_x = DANOperations.instantiate(dan, x, state);
					try {
						try {
							DecompositionIntoSymmetricDANsEvaluation auxEval = new DecompositionIntoSymmetricDANsEvaluation(
									dan_x, newConditioningVariablesList, DANOperations.extendEvidenceCase(evidenceCase, x, state));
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
						DecompositionIntoSymmetricDANsEvaluation eval = null;
						try {
							eval = new DecompositionIntoSymmetricDANsEvaluation(dan_x, newConditioningVariablesList,
									DANOperations.extendEvidenceCase(evidenceCase, decisionVariable, state));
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
						DecompositionIntoSymmetricDANsEvaluation eval;
						eval = new DecompositionIntoSymmetricDANsEvaluation(prioritizedDAN,
								newConditioningVariablesList, evidenceCase);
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
					conditionedUtilityPotentials = DANOperations.conditionPotentials(utilityPotentials,rootDecision);
				} catch (NonProjectablePotentialException | WrongCriterionException e) {
					e.printStackTrace();
				}
				List<TablePotential> maxResult = DiscretePotentialOperations.maxOutVariable(rootDecision,
						conditionedUtilityPotentials);
				setUtility(DANOperations.getUtilityPotential(maxResult));
			}
		}

		for (Variable auxSymVariable : symmetricObservedVariables) {
			try {
				eliminateChanceVariable(auxSymVariable, Arrays.asList(this.getProbability()),
						Arrays.asList(this.getUtility()));
			} catch (IncompatibleEvidenceException | UnexpectedInferenceException e) {
				e.printStackTrace();
			}
		}
	}

	

	

	public static boolean isEmpty(List<Variable> list) {
		return ((list == null) || (list.size() == 0));
	}	

}

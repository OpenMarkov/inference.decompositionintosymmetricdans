package org.openmarkov.inference.decompositionIntoSymmetricDANs;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.InvalidStateException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.model.network.*;
import org.openmarkov.core.model.network.potential.TablePotential;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class DecompositionIntoSymmetricDANsEvaluation extends DANEvaluation {

	public DecompositionIntoSymmetricDANsEvaluation(ProbNet probNet) throws NotEvaluableNetworkException {
		this(probNet, null, null);
	}

	public DecompositionIntoSymmetricDANsEvaluation(ProbNet probNet, EvidenceCase evidence)
			throws NotEvaluableNetworkException {
		this(probNet, null, evidence);
	}

	// TODO: We have to decide how to give the conditioning variables to the
	// method, as in this moment there is
	// an attribute with that name in a superclass, but here we are assuming it
	// is given as a parameter in the method.
	public DecompositionIntoSymmetricDANsEvaluation(ProbNet dan, List<Variable> conditioningVariablesList,
			EvidenceCase evidenceCase) throws NotEvaluableNetworkException {
		super(dan);
		List<Variable> alwaysObservedVariables = DANOperations.getAlwaysObservedVariables(dan,
				conditioningVariablesList, evidenceCase);

		List<Variable> asymmetricObservedVariables = DANOperations.getAsymmetricObservableVariables(dan);
		List<Variable> symmetricObservedVariables = new ArrayList<>();
		symmetricObservedVariables.addAll(alwaysObservedVariables);
		symmetricObservedVariables.removeAll(asymmetricObservedVariables);
		List<Variable> newConditioningVariablesList = DANOperations.join(conditioningVariablesList,
				symmetricObservedVariables);
		if (DANOperations.isSymmetric(dan, evidenceCase)) {
			DANConditionalSymmetricEvaluation evaluation = new DANConditionalSymmetricEvaluation(dan,
					newConditioningVariablesList, evidenceCase);
			setProbabilityAndUtilityFromEvaluation(evaluation);

		} else {
			List<TablePotential> probabilityPotentials = new ArrayList<>();
			List<TablePotential> utilityPotentials = new ArrayList<>();
			if (!asymmetricObservedVariables.isEmpty()) { // If O_A is not empty
				Variable x = DANOperations.selectVariableWithoutAncestorsInVariables(asymmetricObservedVariables, dan);
				for (State state : x.getStates()) {
					ProbNet dan_x = DANOperations.instantiate(dan, x, state);
					try {
						try {
							DecompositionIntoSymmetricDANsEvaluation auxEval = null;
							try {
								auxEval = new DecompositionIntoSymmetricDANsEvaluation(dan_x,
										newConditioningVariablesList, DANOperations.extendEvidenceCase(evidenceCase, x,
												state));
							} catch (InvalidStateException e) {
								// TODO Auto-generated catch block
								e.printStackTrace();
							}
							probabilityPotentials.add(auxEval.getProbability());
							utilityPotentials.add(auxEval.getUtility());
						} catch (UnexpectedInferenceException e) {
							e.printStackTrace();
						}
					} catch (IncompatibleEvidenceException e) {
						e.printStackTrace();
					}
				}
				conditionEliminateChanceAndSetProbabilityAndUtility(dan,probabilityPotentials, utilityPotentials, x);
			} else {
				Variable rootDecision;
				// List<DANEvaluationOutput> x_results;
				List<Node> nextDecisions = DANOperations.getNextDecisions(dan);
				if (nextDecisions.size() == 1) { // If exactly one decision D
													// can be made first
					Variable decisionVariable = nextDecisions.get(0).getVariable();
					for (State state : decisionVariable.getStates()) {
						ProbNet dan_x = DANOperations.instantiate(dan, decisionVariable, state);
						DecompositionIntoSymmetricDANsEvaluation eval = null;
						eval = new DecompositionIntoSymmetricDANsEvaluation(dan_x, newConditioningVariablesList,
								evidenceCase);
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
					List<Node> candidateDecisions = nextDecisions;
					// Prioritize each decision
					for (Node decision : candidateDecisions) {
						ProbNet prioritizedDAN = DANOperations.prioritize(dan, decision);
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
				conditionMaximizeAndSetProbabilityAndUtility(dan,probabilityPotentials, utilityPotentials, rootDecision);
			}
		}

		for (Variable auxSymVariable : symmetricObservedVariables) {
			try {
				eliminateChanceVariable(dan,auxSymVariable, Arrays.asList(this.getProbability()),
						Arrays.asList(this.getUtility()));
			} catch (IncompatibleEvidenceException | UnexpectedInferenceException e) {
				e.printStackTrace();
			}
		}
		if (probability == null){
			probability = DANOperations.createUnityProbabilityPotential();
		}
		if (utility == null){
			utility = DANOperations.createZeroUtilityPotential(dan);
		}
	}

	

	public static boolean isEmpty(List<Variable> list) {
		return ((list == null) || (list.size() == 0));
	}

}

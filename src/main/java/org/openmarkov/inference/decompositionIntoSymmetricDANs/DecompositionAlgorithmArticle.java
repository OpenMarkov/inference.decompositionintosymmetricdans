package org.openmarkov.inference.decompositionIntoSymmetricDANs;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.model.network.*;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.inference.tasks.VariableElimination.VEResolution;
import java.util.ArrayList;
import java.util.List;

public class DecompositionAlgorithmArticle {
	
	public class DANEvaluationOutput {
		
		TablePotential probability;
		public void setProbability(TablePotential probability) {
			this.probability = probability;
		}
		public void setUtility(TablePotential utility) {
			this.utility = utility;
		}
		public TablePotential getProbability() {
			return probability;
		}
		public TablePotential getUtility() {
			return utility;
		}
		TablePotential utility;		
	}	
	

    public DANEvaluationOutput evaluateDSD(ProbNet dan, List<Variable> conditioningVariables, EvidenceCase evidenceCase) {
    	DANEvaluationOutput danOutput = null;
        List<Variable> alwaysObservedVariables = DANOperations.getAlwaysObservedVariables(dan);
        // TODO - Check DANOperations.getAsymmetricObservableVariables
        List<Variable> asymmetricObservedVariables = DANOperations.getAsymmetricObservableVariables(dan);
        if (DANOperations.isSymmetric(dan)) {
        	 // TODO - conditionalSymmetricEvaluation
        	danOutput = conditionalSymmetricEvaluation(dan,join(conditioningVariables,asymmetricObservedVariables),evidenceCase);

        } else if(!asymmetricObservedVariables.isEmpty()) { //If O_A is not empty /

        } else if(DANOperations.getNextDecisions(dan).size() == 1) { // If exactly one decision D can be made first
            Variable decisionVariable = DANOperations.getNextDecisions(dan).get(0).getVariable();
            for (State state : decisionVariable.getStates()) {
                ProbNet dan_d = DANOperations.instantiate(dan, decisionVariable, state);

                // TODO - Recursive call
            }
        } else {
            // Get the decisions that can be made first
            List<Node> candidateDecisions = DANOperations.getNextDecisions(dan);

            // Prioritize each decision
            for (Node decision : candidateDecisions) {
                ProbNet prioritizedDAN = DANOperations.prioritize(dan, decision.getVariable());

                // TODO - Recursive call
            }
        }
        return danOutput;
    }
    
    
    /**
     * @param list1 list of variables
     * @param list2 list of variables
     * @return Join two list of variables, without duplicates
     */
	private List<Variable> join(List<Variable> list1, List<Variable> list2) {
		List<Variable> result;
		result = new ArrayList();
		if (!isEmpty(list1)){
			result.addAll(list1);
		}
		if (!isEmpty(list2)) {
			for (Variable var : list2) {
				if (!result.contains(var)) {
					result.add(var);
				}
			}
		}
		return result;
	}
	
	public boolean isEmpty(List list){
		return ((list==null)||(list.size()==0));
	}

	public DANEvaluationOutput conditionalSymmetricEvaluation(ProbNet dan, List<Variable> conditioningVariables, EvidenceCase evidenceCase){
		VEResolution ver = null;
		try {
			ver = new VEResolution(dan,evidenceCase,conditioningVariables);
		} catch (NotEvaluableNetworkException | IncompatibleEvidenceException
				| UnexpectedInferenceException e) {
			e.printStackTrace();
		}
		DANEvaluationOutput danEval = new DANEvaluationOutput();
		try {
			danEval.setProbability(ver.getProbability());
		} catch (IncompatibleEvidenceException | UnexpectedInferenceException e) {
			e.printStackTrace();
		}
		try {
			danEval.setUtility(ver.getUtility());
		} catch (UnexpectedInferenceException e) {
			e.printStackTrace();
		}
		return danEval;    	
    }
    
    public DANEvaluationOutput evaluateDSD(ProbNet dan) {
    	return evaluateDSD(dan,null,null);
    }

}

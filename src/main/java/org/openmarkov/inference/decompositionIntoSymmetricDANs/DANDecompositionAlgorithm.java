package org.openmarkov.inference.decompositionIntoSymmetricDANs;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.InvalidStateException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.model.network.*;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.inference.tasks.VariableElimination.VEResolution;
//import org.openmarkov.io.probmodel.PGMXWriter;


import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Stack;

public class DANDecompositionAlgorithm extends DANExactAlgorithm {

    public DANDecompositionAlgorithmOutput evaluateDSD(ProbNet dan, List<Variable> conditioningVariables, EvidenceCase evidenceCase) {
    	DANDecompositionAlgorithmOutput danOutput = null;
        List<Variable> alwaysObservedVariables = DANOperations.getAlwaysObservedVariables(dan);
        if (conditioningVariables!=null){
        	alwaysObservedVariables.removeAll(conditioningVariables);
        } 
        removeEvidenceVariablesFrom(alwaysObservedVariables,evidenceCase);
        
        // TODO - Check DANOperations.getAsymmetricObservableVariables
        List<Variable> asymmetricObservedVariables = DANOperations.getAsymmetricObservableVariables(dan);
        List<Variable> symmetricObservedVariables = new ArrayList<>();
        symmetricObservedVariables.addAll(alwaysObservedVariables);
        symmetricObservedVariables.removeAll(asymmetricObservedVariables);
        List<Variable> newConditioningVariables = join(conditioningVariables,symmetricObservedVariables);
		if (DANOperations.isSymmetric(dan,evidenceCase)) {
        	danOutput = conditionalSymmetricEvaluation(dan,newConditioningVariables,evidenceCase);
        } 
        else {
	         if(!asymmetricObservedVariables.isEmpty()) { //If O_A is not empty /
	        	Variable x = selectVariableWithoutAncestorsInList(asymmetricObservedVariables,dan);
	        	List<DANDecompositionAlgorithmOutput> x_results = evaluateDSDForEachStateOfVariable(dan,newConditioningVariables,evidenceCase,x);
	        	DANDecompositionAlgorithmOutput x_results_joint = null;
	        	try {
					x_results_joint = joinDANEvaluationOutputs(x_results,x);
				} catch (NonProjectablePotentialException | WrongCriterionException e) {
					e.printStackTrace();
				}
	        	danOutput = operateChanceVariableElimination(x, x_results_joint);      	
	  	
	        } else {
	        	List<TablePotential> maximumAsList;
	        	Variable rootDecision;
	        	List<DANDecompositionAlgorithmOutput> evaluationOutput;
	        	danOutput = new DANDecompositionAlgorithmOutput();
	        	if(DANOperations.getNextDecisions(dan).size() == 1) { // If exactly one decision D can be made first
		            Variable decisionVariable = DANOperations.getNextDecisions(dan).get(0).getVariable();
		            evaluationOutput = evaluateDSDForEachStateOfVariable(dan,newConditioningVariables,evidenceCase,decisionVariable);	            
		            rootDecision = decisionVariable;
	        	} else {
		            // Get the decisions that can be made first
		            List<Node> candidateDecisions = DANOperations.getNextDecisions(dan);
		            evaluationOutput = new ArrayList<>();
		            // Prioritize each decision
		            for (Node decision : candidateDecisions) {
		                ProbNet prioritizedDAN = DANOperations.prioritize(dan, decision.getVariable());
		                evaluationOutput.add(evaluateDSD(prioritizedDAN, newConditioningVariables,evidenceCase));               
		            }
		            rootDecision = createDummyVariableOfOrder(candidateDecisions);
	        	}
	        	List<TablePotential> probability = evaluationOutput.get(0).getProbability();
	        	danOutput.setProbability(probability);
	        	maximumAsList = joinResultsAndMaximize(rootDecision, evaluationOutput);
				danOutput.setUtility(maximumAsList);
	        }	        
       }
        
        for (Variable auxSymVariable: symmetricObservedVariables){        	
	       	danOutput = operateChanceVariableElimination(auxSymVariable, danOutput);
	    }
        
        return danOutput;
    }


	


	

    
   
    
    private List<DANDecompositionAlgorithmOutput> evaluateDSDForEachStateOfVariable(ProbNet dan,List<Variable> conditioningVariables,EvidenceCase evidenceCase,Variable x){
	    List<DANDecompositionAlgorithmOutput> x_results = new ArrayList<>();
		for (State state : x.getStates()){
			ProbNet dan_x = DANOperations.instantiate(dan, x, state);
			try {
				x_results.add(evaluateDSD(dan_x, conditioningVariables,extendEvidenceCase(evidenceCase,x,state)));
			} catch (InvalidStateException | IncompatibleEvidenceException e) {
				e.printStackTrace();
			}
		}
		return x_results;
    }
    
  
   
	


	

		
	

	public DANDecompositionAlgorithmOutput conditionalSymmetricEvaluation(ProbNet dan, List<Variable> conditioningVariables, EvidenceCase evidenceCase){
		VEResolution ver = null;
		try {
			ver = new VEResolution(dan,evidenceCase,conditioningVariables);
		} catch (NotEvaluableNetworkException | IncompatibleEvidenceException
				| UnexpectedInferenceException e) {
			e.printStackTrace();
		}
		DANDecompositionAlgorithmOutput danEval = new DANDecompositionAlgorithmOutput();
		try {
			danEval.setProbability(Arrays.asList(ver.getProbability()));
		} catch (IncompatibleEvidenceException | UnexpectedInferenceException e) {
			e.printStackTrace();
		}
		try {
			danEval.setUtility(Arrays.asList(ver.getUtility()));
		} catch (UnexpectedInferenceException e) {
			e.printStackTrace();
		}
		return danEval;    	
    }
    
    public DANDecompositionAlgorithmOutput evaluateDSD(ProbNet dan) {
    	return evaluateDSD(dan,null,null);
    }

}

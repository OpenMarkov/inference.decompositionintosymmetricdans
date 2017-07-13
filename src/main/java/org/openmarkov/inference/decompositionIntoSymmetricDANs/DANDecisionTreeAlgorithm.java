package org.openmarkov.inference.decompositionIntoSymmetricDANs;

import java.util.ArrayList;
import java.util.List;

import org.openmarkov.core.dt.DecisionTreeElement;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.InvalidStateException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.TablePotential;

public class DANDecisionTreeAlgorithm extends DANExactAlgorithm {
	
	public DANDecisionTreeAlgorithmOutput evaluate(ProbNet dan, EvidenceCase evidenceCase, int maximumDepth) {
		return evaluate(dan,evidenceCase,0,maximumDepth);		
	}
	
	
	  public DANDecisionTreeAlgorithmOutput evaluate(ProbNet dan, EvidenceCase evidenceCase, int currentDepth,int maximumDepth) {
		  DANDecisionTreeAlgorithmOutput danOutput = null;
	        List<Variable> alwaysObservedVariables = DANOperations.getAlwaysObservedVariables(dan);
	              
	        removeEvidenceVariablesFrom(alwaysObservedVariables,evidenceCase);
	        // TODO - Check DANOperations.getAsymmetricObservableVariables
	        
	        if (currentDepth==maximumDepth){
	        	DANDecompositionAlgorithm auxEvalDSD = new DANDecompositionAlgorithm();
	        	auxEvalDSD.evaluateDSD(dan, null, evidenceCase);
	        }
	        
	      
			if (alwaysObservedVariables.isEmpty() && DANOperations.getNextDecisions(dan).size()==0) {
				//TODO				
	        	//danOutput = conditionalSymmetricEvaluation(dan,newConditioningVariables,evidenceCase);
	        } 
	        else {
		         if(!alwaysObservedVariables.isEmpty()) { //If O_A is not empty /
		        	Variable x = selectVariableWithoutAncestorsInList(alwaysObservedVariables,dan);
		        	List<DANDecompositionAlgorithmOutput> x_results = evaluateForEachStateOfVariable(dan,currentDepth,maximumDepth,evidenceCase,x);
		        	DANDecompositionAlgorithmOutput x_results_joint = null;
		        	try {
						x_results_joint = joinDANEvaluationOutputs(x_results,x);
					} catch (NonProjectablePotentialException | WrongCriterionException e) {
						e.printStackTrace();
					}
		        	danOutput = (DANDecisionTreeAlgorithmOutput) operateChanceVariableElimination(x, x_results_joint);      	
		  	
		        } else {
		        	List<TablePotential> maximumAsList;
		        	Variable rootDecision;
		        	List<DANDecompositionAlgorithmOutput> evaluationOutput;
		        	danOutput = new DANDecisionTreeAlgorithmOutput();
		        	if(DANOperations.getNextDecisions(dan).size() == 1) { // If exactly one decision D can be made first
			            Variable decisionVariable = DANOperations.getNextDecisions(dan).get(0).getVariable();
			            evaluationOutput = evaluateForEachStateOfVariable(dan,currentDepth,maximumDepth,evidenceCase,decisionVariable);	            
			            rootDecision = decisionVariable;
		        	} else {
			            // Get the decisions that can be made first
			            List<Node> candidateDecisions = DANOperations.getNextDecisions(dan);
			            evaluationOutput = new ArrayList<>();
			            // Prioritize each decision
			            for (Node decision : candidateDecisions) {
			                ProbNet prioritizedDAN = DANOperations.prioritize(dan, decision.getVariable());
			                evaluationOutput.add(evaluate(prioritizedDAN,evidenceCase,currentDepth,maximumDepth));               
			            }
			            rootDecision = createDummyVariableOfOrder(candidateDecisions);
		        	}
		        	List<TablePotential> probability = evaluationOutput.get(0).getProbability();
		        	danOutput.setProbability(probability);
		        	maximumAsList = joinResultsAndMaximize(rootDecision, evaluationOutput);
					danOutput.setUtility(maximumAsList);
		        }	        
	       }        
	       
	        
	        return danOutput;
	    }
	  
	  private List<DANDecompositionAlgorithmOutput> evaluateForEachStateOfVariable(ProbNet dan,int currentDepth, int maximumDepth, EvidenceCase evidenceCase,Variable x){
		    List<DANDecompositionAlgorithmOutput> x_results = new ArrayList<>();
			for (State state : x.getStates()){
				ProbNet dan_x = DANOperations.instantiate(dan, x, state);
				try {
					x_results.add(evaluate(dan_x, extendEvidenceCase(evidenceCase,x,state), currentDepth+1,maximumDepth));
				} catch (InvalidStateException | IncompatibleEvidenceException e) {
					e.printStackTrace();
				}
			}
			return x_results;
	  }
	  
	  
	  protected DANDecisionTreeAlgorithmOutput joinDANEvaluationOutputs(
				List<DANDecompositionAlgorithmOutput> x_results, Variable x,boolean includeProbabilityPotentials) {
		  DANDecisionTreeAlgorithmOutput newOutput = (DANDecisionTreeAlgorithmOutput) super.joinDANEvaluationOutputs(x_results, x, includeProbabilityPotentials);
		  
		  //TODO
		///  DecisionTreeElement node = new DecisionTreeElement();
		  
	    	
	    	return newOutput;
		}
	  
	  protected DANDecompositionAlgorithmOutput buildDANOutput(){
			 return new DANDecisionTreeAlgorithmOutput(); 
		 }

}

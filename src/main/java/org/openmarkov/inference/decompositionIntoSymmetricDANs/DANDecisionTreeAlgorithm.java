package org.openmarkov.inference.decompositionIntoSymmetricDANs;

import java.util.List;

import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;

public class DANDecisionTreeAlgorithm extends DANExactAlgorithm {
	
	private int currentDepth;
	private int maximumDepth;
	
	public DANDecisionTreeAlgorithm(){
		this(Integer.MAX_VALUE);		
	}
	
	public DANDecisionTreeAlgorithm(int maximumDepthParam){
		this(0,maximumDepthParam);		
	}

		
	public DANDecisionTreeAlgorithm(int currentDepthParam,int maximumDepthParam){
		this.currentDepth = currentDepthParam;
		this.maximumDepth = maximumDepthParam;
		
	}
	
	
	/*  public DANDecisionTreeAlgorithmOutput evaluate(ProbNet dan, EvidenceCase evidenceCase) {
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
		        	List<DANEvaluationOutput> x_results = evaluateForEachStateOfVariable(dan,currentDepth,maximumDepth,evidenceCase,x);
		        	DANEvaluationOutput x_results_joint = null;
		        	try {
						x_results_joint = joinDANEvaluationOutputs(x_results,x);
					} catch (NonProjectablePotentialException | WrongCriterionException e) {
						e.printStackTrace();
					}
		        	danOutput = (DANDecisionTreeAlgorithmOutput) operateChanceVariableElimination(x, x_results_joint);      	
		  	
		        } else {
		        	List<TablePotential> maximumAsList;
		        	Variable rootDecision;
		        	List<DANEvaluationOutput> evaluationOutput;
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
	    }*/
	  
	
	  
	  
	  protected DANDecisionTreeAlgorithmOutput joinDANEvaluationOutputs(
				List<DANEvaluationOutput> x_results, Variable x,boolean includeProbabilityPotentials) {
		  DANDecisionTreeAlgorithmOutput newOutput = (DANDecisionTreeAlgorithmOutput) super.joinDANEvaluationOutputs(x_results, x, includeProbabilityPotentials);
		  
		  //TODO
		///  DecisionTreeElement node = new DecisionTreeElement();
		  
	    	
	    	return newOutput;
		}
	  
	  protected DANEvaluationOutput buildDANOutput(){
			 return new DANDecisionTreeAlgorithmOutput(); 
		 }

	  
	  
	/*  private List<Variable> nextDecisionsNotInEvidence(ProbNet dan, EvidenceCase evidenceCase){
		  
		  
		  
	  }*/
	  
	  
	  protected boolean thereAreDecisionsWithoutEvidence(ProbNet dan, EvidenceCase evidenceCase){
		  
		  List<Node> decisions = dan.getNodes(NodeType.DECISION);
		  
		  if (evidenceCase!=null){
			  for (Variable var:evidenceCase.getVariables()){
				  try {
					decisions.remove(dan.getNode(var.getName()));
				} catch (NodeNotFoundException e) {				
					e.printStackTrace();
				}
			  }
		  }
		  return decisions.size()>0;		  
	  }
	  
	  
	 
	@Override
	protected boolean noMoreBranching(ProbNet dan, EvidenceCase evidenceCase) {
		return (currentDepth==maximumDepth)||(alwaysObservedVariables.isEmpty() && !thereAreDecisionsWithoutEvidence(dan,evidenceCase));
	}

	
	@Override
	protected DANEvaluationOutput evaluateWithoutBranching(ProbNet dan,
			EvidenceCase evidenceCase) {
		DANDecompositionAlgorithm aux = new DANDecompositionAlgorithm();
		return aux.evaluate(dan,evidenceCase);
	}
	
	@Override
	protected List<Variable> getVariablesThatCanBeBranched() {
		return alwaysObservedVariables;
	}

	@Override
	protected DANExactAlgorithm createInstanceChildOfAlgorithm() {
		return new DANDecisionTreeAlgorithm(currentDepth+1,maximumDepth);
	}

}

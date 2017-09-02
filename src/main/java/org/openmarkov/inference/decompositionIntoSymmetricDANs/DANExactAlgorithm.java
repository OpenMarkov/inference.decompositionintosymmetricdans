package org.openmarkov.inference.decompositionIntoSymmetricDANs;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.InvalidStateException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNetOperations;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.VariableType;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;

public abstract class DANExactAlgorithm {
	
	List<Variable> alwaysObservedVariables;	
	
	protected void initializeSetsOfVariables(ProbNet dan, EvidenceCase evidenceCase){
		 alwaysObservedVariables = DANOperations.getAlwaysObservedVariables(dan);
		 removeEvidenceVariablesFrom(alwaysObservedVariables,evidenceCase);	    
	}
	
	 private List<DANEvaluationOutput> evaluateForEachStateOfVariable(ProbNet dan,EvidenceCase evidenceCase,Variable x){
		    List<DANEvaluationOutput> x_results = new ArrayList<>();
		    System.out.println("Evaluate for each state of variable "+x);
			for (State state : x.getStates()){
				ProbNet dan_x = DANOperations.instantiate(dan, x, state);
				System.out.println("Evaluating for "+x+" = "+state.getName());
				try {
					DANExactAlgorithm auxAlgorithm = createInstanceChildOfAlgorithm();
					x_results.add(auxAlgorithm.evaluate(dan_x, extendEvidenceCase(evidenceCase,x,state)));
				} catch (InvalidStateException | IncompatibleEvidenceException e) {
					e.printStackTrace();
				}
			}
			return x_results;
	 }
	    
	
	
	
	protected abstract DANExactAlgorithm createInstanceChildOfAlgorithm();
	
	public DANEvaluationOutput evaluate(ProbNet dan) {
		return evaluate(dan,null);
	}

	public DANEvaluationOutput evaluate(ProbNet dan, EvidenceCase evidenceCase) {
    	DANEvaluationOutput danOutput = null;
    	initializeSetsOfVariables(dan,evidenceCase);       
             
        if (noMoreBranching(dan,evidenceCase)){
        	danOutput = evaluateWithoutBranching(dan,evidenceCase);
        } 
        else {
	         if(thereAreChanceVariablesForBranching()) { //If O_A is not empty /
	        	Variable x = selectVariableWithoutAncestorsInList(dan);	        	
	        	List<DANEvaluationOutput> x_results = evaluateForEachStateOfVariable(dan,evidenceCase,x);
	        	DANEvaluationOutput x_results_joint = null;
	        	try {
					x_results_joint = joinDANEvaluationOutputs(x_results,x);
				} catch (NonProjectablePotentialException | WrongCriterionException e) {
					e.printStackTrace();
				}
	        	danOutput = operateChanceVariableElimination(x, x_results_joint);      	
	  	
	        } else {
	        	List<TablePotential> maximumAsList;
	        	Variable rootDecision;
	        	List<DANEvaluationOutput> evaluationOutput;
	        	danOutput = new DANEvaluationOutput();
	        	List<Node> nextDecisions = DANOperations.getNextDecisions(dan,evidenceCase);
				if(nextDecisions.size() == 1) { // If exactly one decision D can be made first
		            Variable decisionVariable = nextDecisions.get(0).getVariable();
		            evaluationOutput = evaluateForEachStateOfVariable(dan,evidenceCase,decisionVariable);	            
		            rootDecision = decisionVariable;
	        	} else {
		            // Get the decisions that can be made first
		            evaluationOutput = new ArrayList<>();
		            // Prioritize each decision
		            for (Node decision : nextDecisions) {
		                ProbNet prioritizedDAN = DANOperations.prioritize(dan, decision.getVariable());
		                DANExactAlgorithm auxAlgorithm = createInstanceChildOfAlgorithm();
		                evaluationOutput.add(auxAlgorithm.evaluate(prioritizedDAN,evidenceCase));               
		            }
		            rootDecision = createDummyVariableOfOrder(nextDecisions);
	        	}
	        	List<TablePotential> probability = evaluationOutput.get(0).getProbability();
	        	danOutput.setProbability(probability);
	        	maximumAsList = joinResultsAndMaximize(rootDecision, evaluationOutput);
				danOutput.setUtility(maximumAsList);
	        }	        
       }
       danOutput = executeFinalizationOperations(danOutput);
       return danOutput;
    }

	
	protected DANEvaluationOutput executeFinalizationOperations(DANEvaluationOutput danOutput) {
		return danOutput;		
	}

	private Variable selectVariableWithoutAncestorsInList(ProbNet dan) {
		 return selectVariableWithoutAncestorsInList(getVariablesThatCanBeBranched(),dan);
	}



	protected abstract List<Variable> getVariablesThatCanBeBranched();



	protected boolean thereAreChanceVariablesForBranching(){
		return !getVariablesThatCanBeBranched().isEmpty();
	}



	protected abstract DANEvaluationOutput evaluateWithoutBranching(ProbNet dan,
			EvidenceCase evidenceCase);



	protected abstract boolean noMoreBranching(ProbNet dan, EvidenceCase evidenceCase);


	protected void removeEvidenceVariablesFrom(
			List<Variable> alwaysObservedVariables, EvidenceCase evidenceCase) {
		if (evidenceCase!=null){
        	List<Variable> eviVariables = evidenceCase.getVariables();
        	alwaysObservedVariables.removeAll(eviVariables);
        }		
	}
	
	protected Variable selectVariableWithoutAncestorsInList(
			List<Variable> asymmetricObservedVariables, ProbNet dan) {
    	boolean withoutAncestors = true;
    	boolean selected = false;
    	Variable variableSelected = null;    	
    	for (int i=0;i<asymmetricObservedVariables.size()&&!selected;i++){
    		Variable candidate = asymmetricObservedVariables.get(i);
    		Set<Node> ancestors = ProbNetOperations.getNodeAncestors(dan.getNode(candidate));
    		Set<Variable> ancestorsVariables = new HashSet<>();
    		for (Node node:ancestors){
    			ancestorsVariables.add(node.getVariable());
    		}
    		for (int j=0;i<asymmetricObservedVariables.size();i++){
    			Variable auxVar = asymmetricObservedVariables.get(j);
    			if (auxVar != candidate){
    				withoutAncestors = !ancestorsVariables.contains(auxVar);    				
    			}
    		}
    		if (withoutAncestors){
    			selected = true;
    			variableSelected = candidate;
    		}
    	}    	
		return variableSelected;
	}

	
	protected EvidenceCase extendEvidenceCase(EvidenceCase evidenceCase,
			Variable x, State state) throws InvalidStateException, IncompatibleEvidenceException {
		EvidenceCase newEvi;
		newEvi = new EvidenceCase(evidenceCase);
		newEvi.addFinding(new Finding(x,state));
		return newEvi;
	}
	
	protected DANEvaluationOutput operateChanceVariableElimination(Variable x,
			DANEvaluationOutput x_results_joint) {
		DANEvaluationOutput danOutput = new DANEvaluationOutput();
		TablePotential probProduct = DiscretePotentialOperations
				.multiply(x_results_joint.getProbability());
		List<TablePotential> sumOutResult = DiscretePotentialOperations
				.sumOutVariable(x, Arrays.asList(probProduct));
		TablePotential factorProduct;
		if (sumOutResult.size() > 0) {
			TablePotential newProb = sumOutResult.get(0);
			danOutput.setProbability(Arrays.asList(newProb));
			factorProduct = DiscretePotentialOperations.divide(probProduct,
					newProb);
		} else {
			factorProduct = probProduct;
		}
		List<TablePotential> auxCollPots = new ArrayList<>();
		auxCollPots.add(factorProduct);
		auxCollPots.addAll(x_results_joint.getUtility());
		List<TablePotential> sumOutUtilResult = DiscretePotentialOperations
				.sumOutVariable(x, auxCollPots);
		// danOutput.setUtility(Arrays.asList(sumOutUtilResult.get(1)));
		danOutput.setUtility(Arrays
				.asList(firstUtilityPotential(sumOutUtilResult)));
		return danOutput;
	}
	
	
	protected Variable createDummyVariableOfOrder(List<Node> nodes){
		Variable dummyVariable = new Variable("OD");
		dummyVariable.setVariableType(VariableType.FINITE_STATES);
		State statesDummyVariable []= new State[nodes.size()];
		for (int i=0;i<nodes.size();i++){
			statesDummyVariable[i]= new State(nodes.get(i).getName());
		}
		dummyVariable.setStates(statesDummyVariable);
		return dummyVariable;
		
	}
	
	  protected DANEvaluationOutput joinDANEvaluationOutputs(
				List<DANEvaluationOutput> x_results, Variable x) throws NonProjectablePotentialException, WrongCriterionException {
			return joinDANEvaluationOutputs(x_results,x,true);
		}
		
	protected DANEvaluationOutput joinDANEvaluationOutputs(
			List<DANEvaluationOutput> x_results, Variable x,
			boolean includeProbabilityPotentials) {
		System.out.println("Joining outputs for variable " + x);
		DANEvaluationOutput newOutput = buildDANOutput();
		try {
			newOutput
					.setProbability(includeProbabilityPotentials ? joinPotentials(
							true, x_results, x) : null);
		} catch (NonProjectablePotentialException | WrongCriterionException e1) {
			e1.printStackTrace();
		}
		try {
			newOutput.setUtility(joinPotentials(false, x_results, x));
		} catch (NonProjectablePotentialException | WrongCriterionException e) {
			e.printStackTrace();
		}
		return newOutput;
	}
		 
	protected DANEvaluationOutput buildDANOutput() {
		return new DANEvaluationOutput();
	}
		 
		
		 
	     
	/**
	 * @param getProb
	 * @return The list of probability potentials if getProb, and the list of
	 *         utility potentials otherwise
	 * @throws WrongCriterionException
	 * @throws NonProjectablePotentialException
	 */
	private List<TablePotential> joinPotentials(boolean getProb,
			List<DANEvaluationOutput> x_results, Variable x)
			throws NonProjectablePotentialException, WrongCriterionException {
		List<TablePotential> potentials = new ArrayList<>();
		for (DANEvaluationOutput output : x_results) {
			potentials.add(getProb ? DiscretePotentialOperations
					.multiply(output.getProbability())
					: DiscretePotentialOperations.sum(output.getUtility()));
		}
		List<Variable> newVars = new ArrayList<>();
		newVars.add(x);
		for (TablePotential pot : potentials) {
			newVars = join(newVars, pot.getVariables());
		}
		TreeADDPotential newPot = new TreeADDPotential(newVars, x,
				getProb ? PotentialRole.CONDITIONAL_PROBABILITY
						: PotentialRole.UNSPECIFIED);
		newPot.setCriterion(potentials.get(0).getCriterion());
		newPot.setRootVariable(x);
		List<TreeADDBranch> branches = new ArrayList<>();
		State[] xStates = x.getStates();
		for (int i = 0; i < xStates.length; i++) {
			branches.add(new TreeADDBranch(Arrays.asList(xStates[i]), x,
					potentials.get(i), newVars));
		}
		newPot.setBranches(branches);
		List<TablePotential> projectedPots = newPot.tableProject(null, null);

		return projectedPots;
	}

			
		   
		    
	/**
	 * @param list1
	 *            list of variables
	 * @param list2
	 *            list of variables
	 * @return Join two list of variables, without duplicates
	 */
	public static List<Variable> join(List<Variable> list1, List<Variable> list2) {
		List<Variable> result;
		result = new ArrayList();
		if (!isEmpty(list1)) {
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

	public static boolean isEmpty(List list) {
		return ((list == null) || (list.size() == 0));
	}


			

			
			

	protected List<TablePotential> joinResultsAndMaximize(
			Variable decisionVariable, List<DANEvaluationOutput> x_results) {
		DANEvaluationOutput x_results_joint;
		x_results_joint = joinDANEvaluationOutputs(x_results, decisionVariable,
				false);
		List<TablePotential> maxResult = DiscretePotentialOperations
				.maxOutVariable(decisionVariable, x_results_joint.getUtility());
		List<TablePotential> maximumAsList = Arrays
				.asList(getUtilityPotential(maxResult));
		return maximumAsList;
	}
			

		    



private static TablePotential getUtilityPotential(List<TablePotential> potentials){
	TablePotential util = null;
	boolean utilFound = false;
	for (int i=0;i<potentials.size()&&!utilFound;i++){
		TablePotential aux = potentials.get(i);
		if (aux.isAdditive()){ 
			utilFound = true;
			util = aux;
		}
	}
	return util;
}

//TODO Manolo> Tengo que revisar los métodos getUtilityPotential y firstUtilityPotential
	// para ver si tras eliminar el valor UTILS_2 de PotentialRole ya no hace falta hacer la maniobra del if (result==null) 
private static TablePotential firstUtilityPotential(List<TablePotential> potentials){
	TablePotential result = getUtilityPotential(potentials);
	if (result==null){
		result = potentials.get(0);
	}
	return result;		
}


			
	    
	
	

}

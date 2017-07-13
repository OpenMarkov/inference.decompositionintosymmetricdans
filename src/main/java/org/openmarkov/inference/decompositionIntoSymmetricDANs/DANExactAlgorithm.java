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
	
	protected DANDecompositionAlgorithmOutput operateChanceVariableElimination(Variable x,
			DANDecompositionAlgorithmOutput x_results_joint) {
		DANDecompositionAlgorithmOutput danOutput = new DANDecompositionAlgorithmOutput();
		TablePotential probProduct = DiscretePotentialOperations.multiply(x_results_joint.getProbability());
		List<TablePotential> sumOutResult = DiscretePotentialOperations.sumOutVariable(x, Arrays.asList(probProduct));
		TablePotential factorProduct;
		if (sumOutResult.size()>0){
			TablePotential newProb = sumOutResult.get(0);
			danOutput.setProbability(Arrays.asList(newProb));
			factorProduct = DiscretePotentialOperations.divide(probProduct, newProb);
		}
		else{
			factorProduct = probProduct;
		}
		List<TablePotential> auxCollPots = new ArrayList<>();
		auxCollPots.add(factorProduct);
		auxCollPots.addAll(x_results_joint.getUtility());        	
		List<TablePotential> sumOutUtilResult = DiscretePotentialOperations.sumOutVariable(x,auxCollPots);
		//danOutput.setUtility(Arrays.asList(sumOutUtilResult.get(1)));
		danOutput.setUtility(Arrays.asList(firstUtilityPotential(sumOutUtilResult)));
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
	
	  protected DANDecompositionAlgorithmOutput joinDANEvaluationOutputs(
				List<DANDecompositionAlgorithmOutput> x_results, Variable x) throws NonProjectablePotentialException, WrongCriterionException {
			return joinDANEvaluationOutputs(x_results,x,true);
		}
		
		 protected DANDecompositionAlgorithmOutput joinDANEvaluationOutputs(
					List<DANDecompositionAlgorithmOutput> x_results, Variable x,boolean includeProbabilityPotentials) {
		    	DANDecompositionAlgorithmOutput newOutput = buildDANOutput();
		    	try {
					newOutput.setProbability(includeProbabilityPotentials?joinPotentials(true,x_results,x):null);
				} catch (NonProjectablePotentialException | WrongCriterionException e1) {
					e1.printStackTrace();
				}
		    	try {
					newOutput.setUtility(joinPotentials(false,x_results,x));
				} catch (NonProjectablePotentialException | WrongCriterionException e) {
					e.printStackTrace();
				}
		    	return newOutput;
			}
		 
		 
		 protected DANDecompositionAlgorithmOutput buildDANOutput(){
			 return new DANDecompositionAlgorithmOutput(); 
		 }
	    
	
		 
		 private TablePotential firstUtilityPotential(List<TablePotential> potentials){
				TablePotential result = null;
				boolean found = false;
				for (int i=0;i<potentials.size()&&!found;i++){
					TablePotential aux = potentials.get(i);
					if (aux.getPotentialRole()==PotentialRole.UTIL_2){
						found = true;
						result = aux;
					}
				}
				if (result==null){
					result = potentials.get(0);
				}
				return result;		
			}

	
		 
	     
		    /**
		     * @param getProb
		     * @return The list of probability potentials if getProb, and the list of utility potentials otherwise
		     * @throws WrongCriterionException 
		     * @throws NonProjectablePotentialException 
		     */
		    private List<TablePotential> joinPotentials(boolean getProb,List<DANDecompositionAlgorithmOutput> x_results, Variable x) throws NonProjectablePotentialException, WrongCriterionException{
		    	List<TablePotential> potentials = new ArrayList<>();
		    	for (DANDecompositionAlgorithmOutput output: x_results){
		    		potentials.add(getProb?DiscretePotentialOperations.multiply(output.getProbability()):DiscretePotentialOperations.sum(output.getUtility()));
		    	}
		    	List<Variable> newVars = new ArrayList<>();
		    	newVars.add(x);
		    	for (TablePotential pot:potentials){
		    		newVars = join(newVars,pot.getVariables());
		    	}
		    	TreeADDPotential newPot = new TreeADDPotential(newVars,x,getProb?PotentialRole.CONDITIONAL_PROBABILITY:PotentialRole.UTIL_2);
		    	newPot.setRootVariable(x);
		    	List<TreeADDBranch> branches = new ArrayList<>();
		    	State[] xStates = x.getStates();
		    	for (int i=0;i<xStates.length;i++){
		    		branches.add(new TreeADDBranch(Arrays.asList(xStates[i]),x,potentials.get(i),newVars));    		
		    	}
		    	newPot.setBranches(branches);
		    	List<TablePotential> projectedPots = newPot.tableProject(null, null);
		    	
		    	return projectedPots;    	 
		    }

			
		   
		    
		    /**
		     * @param list1 list of variables
		     * @param list2 list of variables
		     * @return Join two list of variables, without duplicates
		     */
			public static List<Variable> join(List<Variable> list1, List<Variable> list2) {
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
			
			public static boolean isEmpty(List list){
				return ((list==null)||(list.size()==0));
			}



			

			
			

			protected List<TablePotential> joinResultsAndMaximize(
					Variable decisionVariable, List<DANDecompositionAlgorithmOutput> x_results) {
				DANDecompositionAlgorithmOutput x_results_joint;
				x_results_joint = joinDANEvaluationOutputs(x_results,decisionVariable,false);            
				List<TablePotential> maxResult = DiscretePotentialOperations.maxOutVariable(decisionVariable,x_results_joint.getUtility());
				List<TablePotential> maximumAsList = Arrays.asList(getUtilityPotential(maxResult));
				return maximumAsList;
			}
			

		    



private TablePotential getUtilityPotential(List<TablePotential> potentials){
	TablePotential util = null;
	boolean utilFound = false;
	for (int i=0;i<potentials.size()&&!utilFound;i++){
		TablePotential aux = potentials.get(i);
		if (aux.getPotentialRole()==PotentialRole.UTIL_2){ 
			utilFound = true;
			util = aux;
		}
	}
	return util;
}
			
	    
	
	

}

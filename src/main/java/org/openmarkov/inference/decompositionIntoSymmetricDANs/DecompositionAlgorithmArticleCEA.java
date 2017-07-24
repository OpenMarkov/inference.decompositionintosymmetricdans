package org.openmarkov.inference.decompositionIntoSymmetricDANs;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.InvalidStateException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.PotentialOperationException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.model.network.*;
import org.openmarkov.core.model.network.potential.GTablePotential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.inference.tasks.VariableElimination.VEResolution;
import org.openmarkov.inference.variableElimination.operation.CEPotentialOperation;
//import org.openmarkov.io.probmodel.PGMXWriter;


import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class DecompositionAlgorithmArticleCEA {

	/** Struct class to store output results: probability, utility (that can be unicriteria 
	 * (<code>List</code> of <code>TablePotential</code>) or bicriteria (<code>List</code> of 
	 * <code>GTablePotential</code> of <code>CEP</code>s)) 
	 * and whether it is unicriteria or bicriteria */
	public class DANEvaluationOutputCEA {

		// Attributes
		private List<TablePotential> probabilities;
		private List<TablePotential> utilities; // Can be a GTablePotential<CEP>

		private boolean isBicriterion = false;

		// Getters and Setters
		// Probability
		public void setProbability(TablePotential probability) {
			this.probabilities = Arrays.asList(probability);
		}
		public void setProbability(List<TablePotential> probabilities) {
			this.probabilities = probabilities;
		}
		public List<TablePotential> getProbability() {
			return probabilities;
		}

		// Utility
		public void setUtility(List<TablePotential> utility) {
			isBicriterion = (utility.size() > 0 && utility.get(0).getClass() == GTablePotential.class);
			this.utilities = utility; 
		}
		public void setUtility(TablePotential utility) {
			isBicriterion = (utility.getClass() == GTablePotential.class);
			this.utilities = new ArrayList<TablePotential>(1);
			this.utilities.add(utility);
		}
		public List<TablePotential> getUtility() {
			return utilities;
		}

		// Unicriterion or bicriterion
		public boolean isUnicriterion() {
			return !isBicriterion;
		}
		public boolean isBicriterion() {
			return isBicriterion;
		}
	}

	private boolean isBicriterion = false;
	
	/**
	 * @param dan
	 * @return DANEvaluationOutputCEA
	 */
	public DANEvaluationOutputCEA evaluateDSD(ProbNet dan) {
		return evaluateDSD_CEA(dan,null,null);
	}

	/**
	 * @param dan. <code>ProbNet</code>
	 * @param conditioningVariables. <code>List</code> of <code>Variable</code>
	 * @param evidenceCase. <code>EvidenceCase</code>
	 * @return A <code>DANEvaluationOutputCEA</code>
	 */
	public DANEvaluationOutputCEA evaluateDSD_CEA(
			ProbNet dan, 
			List<Variable> conditioningVariables, 
			EvidenceCase evidenceCase) {
		DANEvaluationOutputCEA danOutput = null;
		List<Variable> alwaysObservedVariables = DANOperations.getAlwaysObservedVariables(dan);
		if (conditioningVariables!=null){
			alwaysObservedVariables.removeAll(conditioningVariables);
		}        
		if (evidenceCase != null){
			List<Variable> eviVariables = evidenceCase.getVariables();
			alwaysObservedVariables.removeAll(eviVariables);
		}
		// TODO - Check DANOperations.getAsymmetricObservableVariables
		List<Variable> asymmetricObservedVariables = DANOperations.getAsymmetricObservableVariables(dan);
		List<Variable> symmetricObservedVariables = new ArrayList<>();
		symmetricObservedVariables.addAll(alwaysObservedVariables);
		symmetricObservedVariables.removeAll(asymmetricObservedVariables);
		List<Variable> newConditioningVariables = joinLists(conditioningVariables,symmetricObservedVariables);
		if (DANOperations.isSymmetric(dan,evidenceCase)) {
			danOutput = conditionalSymmetricEvaluation(dan, newConditioningVariables, evidenceCase);
			isBicriterion |= danOutput.isBicriterion(); 
		} 
		else {
			if( !asymmetricObservedVariables.isEmpty()) { //If O_A is not empty /
				Variable x = selectVariableWithoutAncestorsInAsymmetricObservedVariables(asymmetricObservedVariables,dan);
				List<DANEvaluationOutputCEA> x_results = evaluateDSDForEachStateOfVariable(dan,newConditioningVariables,evidenceCase,x);
				DANEvaluationOutputCEA x_results_joint = null;
				x_results_joint = joinDANEvaluationOutputs(x_results, x, true);
				danOutput = operateChanceVariableElimination(x, x_results_joint);      	

			} else {
				List<TablePotential> maximumAsList;
				Variable rootDecision;
				List<DANEvaluationOutputCEA> x_results;
				danOutput = new DANEvaluationOutputCEA();
				if (DANOperations.getNextDecisions(dan).size() == 1) { // If exactly one decision D can be made first
					Variable decisionVariable = DANOperations.getNextDecisions(dan).get(0).getVariable();
					x_results = evaluateDSDForEachStateOfVariable(dan,newConditioningVariables,evidenceCase,decisionVariable);	            
					rootDecision = decisionVariable;
				} else {
					// Get the decisions that can be made first
					List<Node> candidateDecisions = DANOperations.getNextDecisions(dan);
					x_results = new ArrayList<>();
					// Prioritize each decision
					for (Node decision : candidateDecisions) {
						ProbNet prioritizedDAN = DANOperations.prioritize(dan, decision.getVariable());
						x_results.add(evaluateDSD_CEA(prioritizedDAN, newConditioningVariables,evidenceCase));               
					}
					rootDecision = createDummyVariableOfOrder(candidateDecisions);
				}
				List<TablePotential> probability = x_results.get(0).getProbability();
				danOutput.setProbability(probability);
				maximumAsList = joinResultsAndMaximize(rootDecision, x_results);
				danOutput.setUtility(maximumAsList);
			}	        
		}

		for (Variable auxSymVariable: symmetricObservedVariables){        	
			danOutput = operateChanceVariableElimination(auxSymVariable, danOutput);
		}

		return danOutput;
	}

	/**
	 * @param dan
	 * @param conditioningVariables
	 * @param evidenceCase
	 * @return A <code>DANEvaluationOutputCEA</code>
	 */
	public DANEvaluationOutputCEA conditionalSymmetricEvaluation(
			ProbNet dan, List<Variable> conditioningVariables, EvidenceCase evidenceCase) {
		DANEvaluationOutputCEA danEval = null;
		try {
			VEResolution veResolution = null;
			veResolution = new VEResolution(dan, evidenceCase, conditioningVariables);
			danEval = new DANEvaluationOutputCEA();
			danEval.setProbability(veResolution.getProbability());
//			if (!isBicriterion) {
				danEval.setUtility(veResolution.getUtility());
//          } else {
//		    }
		} catch (NotEvaluableNetworkException | IncompatibleEvidenceException | UnexpectedInferenceException e) {
			System.err.println(e.getMessage());
			e.printStackTrace();
		}
		return danEval;    	
	}

	/**
	 * @param x. <code>Variable</code>
	 * @param x_results_joint. <code> DANEvaluationOutputCEA</code>
	 * @return <code>DANEvaluationOutputCEA</code>
	 */
	private DANEvaluationOutputCEA operateChanceVariableElimination(Variable x,
			DANEvaluationOutputCEA x_results_joint) {
		DANEvaluationOutputCEA danOutput = new DANEvaluationOutputCEA();;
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

	


	/**
	 * @param decisionVariable
	 * @param x_results
	 * @return List of TablePotential
	 */
	private List<TablePotential> joinResultsAndMaximize(
			Variable decisionVariable, List<DANEvaluationOutputCEA> x_results) {
		DANEvaluationOutputCEA x_results_joint;
		x_results_joint = joinDANEvaluationOutputs(x_results,decisionVariable,false);
		List<TablePotential> maxResult = null;
		if (isBicriterion) {
			try {
				maxResult = new ArrayList<TablePotential>(1);
				maxResult.add(CEPotentialOperation.ceMaximize(
						(GTablePotential)x_results_joint.getUtility().get(0), decisionVariable));
			} catch (PotentialOperationException e) {
				e.printStackTrace();
			}
		} else {
			maxResult = DiscretePotentialOperations.maxOutVariable(decisionVariable,x_results_joint.getUtility());
		}
		List<TablePotential> maximumAsList = Arrays.asList(getUtilityPotential(maxResult));
		return maximumAsList;
	}


	/**
	 * @param nodes
	 * @return Variable
	 */
	private Variable createDummyVariableOfOrder(List<Node> nodes) {
		Variable dummyVariable = new Variable("OD");
		dummyVariable.setVariableType(VariableType.FINITE_STATES);
		State statesDummyVariable []= new State[nodes.size()];
		for (int i=0;i<nodes.size();i++){
			statesDummyVariable[i]= new State(nodes.get(i).getName());
		}
		dummyVariable.setStates(statesDummyVariable);
		return dummyVariable;

	}

	/**
	 * @param potentials
	 * @return
	 */
	//TODO Ver TODO del método firstUtilityPotential...
	private TablePotential getUtilityPotential(List<TablePotential> potentials){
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
	
	/**
	 * @param potentials
	 * @return TablePotential
	 */
	//TODO Manolo> Manuel, tengo que revisar los métodos getUtilityPotential y firstUtilityPotential
	// para ver si tras eliminar el valor UTILS_2 de PotentialRole ya no hace falta hacer la maniobra del if (result==null) 
	private TablePotential firstUtilityPotential(List<TablePotential> potentials){
		TablePotential result = getUtilityPotential(potentials);
		if (result==null){ // TODO Comprobar si esto es un error
			result = potentials.get(0);
		}
		return result;		
	}

	/**
	 * @param x_results
	 * @param x
	 * @param includeProbabilityPotentials
	 * @return DANEvaluationOutputCEA
	 */
	private DANEvaluationOutputCEA joinDANEvaluationOutputs(
			List<DANEvaluationOutputCEA> x_results, Variable x, boolean includeProbabilityPotentials) {
		DANEvaluationOutputCEA newOutput = new DANEvaluationOutputCEA();
		for (int i = 0; !isBicriterion && x_results.size() < i; i++) {
			isBicriterion |= x_results.get(i).isBicriterion();
		}
		try {
			if (!isBicriterion) {
				newOutput.setProbability(includeProbabilityPotentials ? 
							joinPotentials(true, x_results, x) 
						: 
							null);
				newOutput.setUtility(joinPotentials(false, x_results, x));
			} else {
				
			}
		} catch (NonProjectablePotentialException | WrongCriterionException e1) {
			e1.printStackTrace();
		}
		return newOutput;
	}


	/**
	 * @param dan
	 * @param conditioningVariables
	 * @param evidenceCase
	 * @param x
	 * @return List of DANEvaluationOutputCEA
	 */
	private List<DANEvaluationOutputCEA> evaluateDSDForEachStateOfVariable(ProbNet dan,List<Variable> conditioningVariables,EvidenceCase evidenceCase,Variable x){
		List<DANEvaluationOutputCEA> x_results = new ArrayList<>();
		for (State state : x.getStates()){
			ProbNet dan_x = DANOperations.instantiate(dan, x, state);
			try {
				x_results.add(evaluateDSD_CEA(dan_x, conditioningVariables,extendEvidenceCase(evidenceCase,x,state)));
			} catch (InvalidStateException | IncompatibleEvidenceException e) {
				e.printStackTrace();
			}
		}
		return x_results;
	}


	/**
	 * @param getProb. <code>boolean</code>
	 * @param x_results <code>List</code> of <code>DANEvaluationOutputCEA</code>
	 * @return If getProb the list of probability potentials, otherwise the list of utility potentials
	 * @throws WrongCriterionException 
	 * @throws NonProjectablePotentialException 
	 */
	private List<TablePotential> joinPotentials(
			boolean getProb,
			List<DANEvaluationOutputCEA> x_results, 
			Variable x)
					throws NonProjectablePotentialException, WrongCriterionException{
		List<TablePotential> potentials = new ArrayList<>();
		for (DANEvaluationOutputCEA output: x_results) {
			TablePotential potential = null;
			if (getProb) {
				potential = DiscretePotentialOperations.multiply(output.getProbability());
			} else {
				if (isBicriterion) {
					try {
						potential = CEPotentialOperation.ceMaximize((GTablePotential)output.getUtility(), x);
					} catch (PotentialOperationException e) {
						System.err.println("Error in maximization Cost-Effectiveness Potential");
						System.err.println(e.getStackTrace());
					}
				} else {
					potential = DiscretePotentialOperations.sum(output.getUtility());
				}
			}
			potentials.add(potential);
		}
		List<Variable> newVars = new ArrayList<>();
		newVars.add(x);
		for (TablePotential potential : potentials) {
			newVars = joinLists(newVars,potential.getVariables());
		}
		TreeADDPotential newPot = new TreeADDPotential(newVars,x,getProb?PotentialRole.CONDITIONAL_PROBABILITY:PotentialRole.UNSPECIFIED);
		newPot.setRootVariable(x);
		List<TreeADDBranch> branches = new ArrayList<>();
		State[] xStates = x.getStates();
		for (int i=0;i<xStates.length;i++) {
			branches.add(new TreeADDBranch(Arrays.asList(xStates[i]),x,potentials.get(i),newVars));    		
		}
		newPot.setBranches(branches);
		List<TablePotential> projectedPots = newPot.tableProject(null, null);

		return projectedPots;    	 
	}
	
	/**
	 * @param evidenceCase <code>EvidenceCase</code>
	 * @param x <code>Variable</code>
	 * @param state <code>State</code>
	 * @return <code>EvidenceCase</code>
	 * @throws InvalidStateException
	 * @throws IncompatibleEvidenceException
	 */
	private EvidenceCase extendEvidenceCase(
			EvidenceCase evidenceCase,
			Variable x, 
			State state) 
					throws InvalidStateException, IncompatibleEvidenceException {
		EvidenceCase newEvi;
		newEvi = new EvidenceCase(evidenceCase);
		newEvi.addFinding(new Finding(x,state));
		return newEvi;
	}

	/**
	 * @param asymmetricObservedVariables. <code>List</code> of <code>Variable</code>
	 * @param dan. <code>ProbNet</code>
	 * @return Variable
	 */
	private Variable selectVariableWithoutAncestorsInAsymmetricObservedVariables(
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


	/**
	 * @param list1 list of variables
	 * @param list2 list of variables
	 * @return Join two list of variables, without duplicates
	 */
	public static List<Variable> joinLists(List<Variable> list1, List<Variable> list2) {
		Set<Variable> auxResult = new LinkedHashSet<Variable>();
		if (list1 != null) {
			auxResult.addAll(list1);
		}
		if (list2 != null) {
			auxResult.addAll(list2);
		}
		List<Variable> result = new ArrayList<Variable>(auxResult.size());
		result.addAll(auxResult);
		return result;
	}

}

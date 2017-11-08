package org.openmarkov.inference.decompositionIntoSymmetricDANs;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.InvalidStateException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.model.network.*;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDBranch;
import org.openmarkov.core.model.network.potential.treeadd.TreeADDPotential;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.inference.tasks.VariableElimination.VEResolution;
//import org.openmarkov.io.probmodel.PGMXWriter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Stack;

public class DecompositionIntoSymmetricDANsEvaluationAlgorithm extends
		DANEvaluationAlgorithm {

	public DecompositionIntoSymmetricDANsEvaluationAlgorithm(ProbNet probNet) throws NotEvaluableNetworkException {
		super(probNet);
		// TODO Auto-generated constructor stub
	}

/*	public DecompositionIntoSymmetricDANsEvaluationAlgorithm(ProbNet dan,List<Variable> conditioningVariables, EvidenceCase evidenceCase)
				throws NotEvaluableNetworkException {
			super(dan);
			DANConditionalSymmetricEvaluationAlgorithm evaluation;
		 	List<Variable> alwaysObservedVariables = DANOperations.getAlwaysObservedVariables(dan);
	        if (conditioningVariables!=null){
	        	alwaysObservedVariables.removeAll(conditioningVariables);
	        }        
	        if (evidenceCase!=null){
	        	List<Variable> eviVariables = evidenceCase.getVariables();
	        	alwaysObservedVariables.removeAll(eviVariables);
	        }
	        // TODO - Check DANOperations.getAsymmetricObservableVariables
	        List<Variable> asymmetricObservedVariables = DANOperations.getAsymmetricObservableVariables(dan);
	        List<Variable> symmetricObservedVariables = new ArrayList<>();
	        symmetricObservedVariables.addAll(alwaysObservedVariables);
	        symmetricObservedVariables.removeAll(asymmetricObservedVariables);
	        List<Variable> newConditioningVariables = join(conditioningVariables,symmetricObservedVariables);
			if (DANOperations.isSymmetric(dan,evidenceCase)) {
	        	evaluation = new DANConditionalSymmetricEvaluationAlgorithm(dan,newConditioningVariables,evidenceCase);
	        } 
	        else {
		         if(!asymmetricObservedVariables.isEmpty()) { //If O_A is not empty /
		        	Variable x = selectVariableWithoutAncestorsInAsymmetricObservedVariables(asymmetricObservedVariables,dan);
		        	List<TablePotential> probabilityPotentials = new ArrayList<>();
		        	List<TablePotential> utilityPotentials = new ArrayList<>();
		        	for (State state : x.getStates()){
		  				ProbNet dan_x = DANOperations.instantiate(dan, x, state);
		  				DecompositionIntoSymmetricDANsEvaluationAlgorithm auxEval = new DecompositionIntoSymmetricDANsEvaluationAlgorithm(dan_x, conditioningVariables,extendEvidenceCase(evidenceCase,x,state));
		  				try {
		  					probabilityPotentials.add(auxEval.getProbability());
		  					utilityPotentials.add(auxEval.getUtility());
		  				} catch (InvalidStateException | IncompatibleEvidenceException e) {
		  					e.printStackTrace();
		  				}
		  			}
		        	List<TablePotential> jointProbabilityPotentials;
					try {
						jointProbabilityPotentials =  joinPotentials(true,probabilityPotentials,utilityPotentials,x);
					} catch (NonProjectablePotentialException | WrongCriterionException e1) {
						e1.printStackTrace();
					}
			    	List<TablePotential> jointUtilityPotentials;
					try {
						jointUtilityPotentials = joinPotentials(false,probabilityPotentials,utilityPotentials,x);
					} catch (NonProjectablePotentialException | WrongCriterionException e) {
						e.printStackTrace();
					}
			    	operateChanceVariableElimination(x, jointProbabilityPotentials, jointUtilityPotentials);      	
		  	
		        } else {
		        	List<TablePotential> maximumAsList;
		        	Variable rootDecision;
		        	List<TablePotential> probabilityPotentials = new ArrayList<>();
		        	List<TablePotential> utilityPotentials = new ArrayList<>();;
		        	List<DANEvaluationAlgorithm> x_evaluations;
		        	//List<DANEvaluationOutput> x_results;
		        	if(DANOperations.getNextDecisions(dan).size() == 1) { // If exactly one decision D can be made first
			            Variable decisionVariable = DANOperations.getNextDecisions(dan).get(0).getVariable();
			           // x_evaluations = evaluateDSDForEachStateOfVariable(dan,newConditioningVariables,evidenceCase,decisionVariable);	
			            
			        	List<List<TablePotential>> results = new ArrayList<>();
			    		
			    		List<DANEvaluationOutput> x_results = new ArrayList<>();
			    		for (State state : decisionVariable.getStates()) {
			    			ProbNet dan_x = DANOperations.instantiate(dan, decisionVariable, state);
			    			DecompositionIntoSymmetricDANsEvaluationAlgorithm eval ;
			    			try {
			    				eval = new  DecompositionIntoSymmetricDANsEvaluationAlgorithm(dan_x, conditioningVariables,extendEvidenceCase(evidenceCase, decisionVariable, state)));
			    			} catch (InvalidStateException | IncompatibleEvidenceException e) {
			    				e.printStackTrace();
			    			}
			    			probabilityPotentials.add(eval.getProbability());
			    			utilityPotentials.add(eval.getUtility());			    			
			    		}
			            rootDecision = decisionVariable;
		        	} else {
			            // Get the decisions that can be made first
			            List<Node> candidateDecisions = DANOperations.getNextDecisions(dan);
			            // Prioritize each decision
			            for (Node decision : candidateDecisions) {
			                ProbNet prioritizedDAN = DANOperations.prioritize(dan, decision.getVariable());
			                DecompositionIntoSymmetricDANsEvaluationAlgorithm eval ;
			                eval = new  DecompositionIntoSymmetricDANsEvaluationAlgorithm(prioritizedDAN, newConditioningVariables,evidenceCase));  
			                probabilityPotentials.add(eval.getProbability());
			    			utilityPotentials.add(eval.getUtility());
			            }
			            rootDecision = createDummyVariableOfOrder(candidateDecisions);
		        	}
		        	setProbability(probabilityPotentials.get(0));
		        	maximumAsList = joinResultsAndMaximize(rootDecision, x_results);
					danOutput.setUtility(maximumAsList);
		        }	        
	       }
	        
	        for (Variable auxSymVariable: symmetricObservedVariables){        	
		       	danOutput = operateChanceVariableElimination(auxSymVariable, danOutput);
		    }
	        
	        return danOutput;
		}

	private void operateChanceVariableElimination(Variable x,
			List<TablePotential> probabilityPotentials,
			List<TablePotential> utilityPotentials) {
		TablePotential probProduct = DiscretePotentialOperations
				.multiply(probabilityPotentials);
		List<TablePotential> sumOutResult = DiscretePotentialOperations
				.sumOutVariable(x, Arrays.asList(probProduct));
		TablePotential factorProduct;
		if (sumOutResult.size() > 0) {
			TablePotential newProb = sumOutResult.get(0);
			setProbability(newProb);
			factorProduct = DiscretePotentialOperations.divide(probProduct,
					newProb);
		} else {
			factorProduct = probProduct;
		}
		List<TablePotential> auxCollPots = new ArrayList<>();
		auxCollPots.add(factorProduct);
		auxCollPots.addAll(utilityPotentials);
		List<TablePotential> sumOutUtilResult = DiscretePotentialOperations
				.sumOutVariable(x, auxCollPots);
		setUtility(firstUtilityPotential(sumOutUtilResult));
	}

	private TablePotential firstUtilityPotential(List<TablePotential> potentials) {
		TablePotential result = null;
		boolean found = false;
		for (int i = 0; i < potentials.size() && !found; i++) {
			TablePotential aux = potentials.get(i);
			if (aux.getPotentialRole() == PotentialRole.UNSPECIFIED) {
				found = true;
				result = aux;
			}
		}
		if (result == null) {
			result = potentials.get(0);
		}
		return result;
	}

	private TablePotential joinResultsAndMaximize(
			Variable decisionVariable, List<DANEvaluationOutput> x_results) {
		DANEvaluationOutput x_results_joint;
		x_results_joint = joinDANEvaluationOutputs(x_results, decisionVariable,
				false);
		List<TablePotential> maxResult = DiscretePotentialOperations
				.maxOutVariable(decisionVariable, x_results_joint.getUtility());
		return getUtilityPotential(maxResult);
	}

	private Variable createDummyVariableOfOrder(List<Node> nodes) {
		Variable dummyVariable = new Variable("OD");
		dummyVariable.setVariableType(VariableType.FINITE_STATES);
		State statesDummyVariable[] = new State[nodes.size()];
		for (int i = 0; i < nodes.size(); i++) {
			statesDummyVariable[i] = new State(nodes.get(i).getName());
		}
		dummyVariable.setStates(statesDummyVariable);
		return dummyVariable;

	}

	private DANEvaluationOutput joinDANEvaluationOutputs(
			List<DANEvaluationOutput> x_results, Variable x)
			throws NonProjectablePotentialException, WrongCriterionException {
		return joinDANEvaluationOutputs(x_results, x, true);
	}

	private TablePotential getUtilityPotential(List<TablePotential> potentials) {
		TablePotential util = null;
		boolean utilFound = false;
		for (int i = 0; i < potentials.size() && !utilFound; i++) {
			TablePotential aux = potentials.get(i);
			if (aux.getPotentialRole() == PotentialRole.UNSPECIFIED) {
				utilFound = true;
				util = aux;
			}
		}
		return util;
	}

	private DANEvaluationOutput joinDANEvaluationOutputs(
			List<DANEvaluationOutput> x_results, Variable x,
			boolean includeProbabilityPotentials) {
		DANEvaluationOutput newOutput = new DANEvaluationOutput();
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

	*//**
	 * @param dan
	 * @param conditioningVariables
	 * @param evidenceCase
	 * @param x
	 * @return A list with two elements: The first element is a list of probability potentials, each one of the evaluation for a state of X;
	 * the second element is a list of utility potentials, each one of the evaluation of a state of X.	 
	 *//*
	private List<DANEvaluationAlgorithm> evaluateDSDForEachStateOfVariable(
			ProbNet dan, List<Variable> conditioningVariables,
			EvidenceCase evidenceCase, Variable x) {
		List<List<TablePotential>> results = new ArrayList<>();
		
		List<DANEvaluationOutput> x_results = new ArrayList<>();
		for (State state : x.getStates()) {
			ProbNet dan_x = DANOperations.instantiate(dan, x, state);
			try {
				x_results.add(evaluateDSD(dan_x, conditioningVariables,
						extendEvidenceCase(evidenceCase, x, state)));
			} catch (InvalidStateException | IncompatibleEvidenceException e) {
				e.printStackTrace();
			}
		}
		return x_results;
	}

	*//**
	 * @param getProb
	 * @return The list of probability potentials if getProb, and the list of
	 *         utility potentials otherwise
	 * @throws WrongCriterionException
	 * @throws NonProjectablePotentialException
	 *//*
	private List<TablePotential> joinPotentials(boolean getProb,
			List<TablePotential> probabilityPotentials,
			List<TablePotential> utilityPotentials, Variable x)
			throws NonProjectablePotentialException, WrongCriterionException {
		List<TablePotential> potentialsList;
		if (getProb) {
			potentialsList = probabilityPotentials;
		} else {
			potentialsList = utilityPotentials;
		}
		List<TablePotential> potentials = new ArrayList<>();
		potentials.addAll(potentialsList);
		List<Variable> newVars = new ArrayList<>();
		newVars.add(x);
		for (TablePotential pot : potentials) {
			newVars = join(newVars, pot.getVariables());
		}
		TreeADDPotential newPot = new TreeADDPotential(newVars, x,
				getProb ? PotentialRole.CONDITIONAL_PROBABILITY
						: PotentialRole.UNSPECIFIED);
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

	private EvidenceCase extendEvidenceCase(EvidenceCase evidenceCase,
			Variable x, State state) throws InvalidStateException,
			IncompatibleEvidenceException {
		EvidenceCase newEvi;
		newEvi = new EvidenceCase(evidenceCase);
		newEvi.addFinding(new Finding(x, state));
		return newEvi;
	}

	private Variable selectVariableWithoutAncestorsInAsymmetricObservedVariables(
			List<Variable> asymmetricObservedVariables, ProbNet dan) {
		boolean withoutAncestors = true;
		boolean selected = false;
		Variable variableSelected = null;
		for (int i = 0; i < asymmetricObservedVariables.size() && !selected; i++) {
			Variable candidate = asymmetricObservedVariables.get(i);
			Set<Node> ancestors = ProbNetOperations.getNodeAncestors(dan
					.getNode(candidate));
			Set<Variable> ancestorsVariables = new HashSet<>();
			for (Node node : ancestors) {
				ancestorsVariables.add(node.getVariable());
			}
			for (int j = 0; i < asymmetricObservedVariables.size(); i++) {
				Variable auxVar = asymmetricObservedVariables.get(j);
				if (auxVar != candidate) {
					withoutAncestors = !ancestorsVariables.contains(auxVar);
				}
			}
			if (withoutAncestors) {
				selected = true;
				variableSelected = candidate;
			}
		}
		return variableSelected;
	}

	*//**
	 * @param list1
	 *            list of variables
	 * @param list2
	 *            list of variables
	 * @return Join two list of variables, without duplicates
	 *//*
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

	public DANEvaluationOutput conditionalSymmetricEvaluation(ProbNet dan,
			List<Variable> conditioningVariables, EvidenceCase evidenceCase) {
		VEResolution ver = null;
		try {
			ver = new VEResolution(dan, evidenceCase, conditioningVariables);
		} catch (NotEvaluableNetworkException | IncompatibleEvidenceException
				| UnexpectedInferenceException e) {
			e.printStackTrace();
		}
		DANEvaluationOutput danEval = new DANEvaluationOutput();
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
	
*/
}

package org.openmarkov.inference.decompositionIntoSymmetricDANs;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;

import org.openmarkov.core.exception.CostEffectivenessException;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.PotentialOperationException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.inference.tasks.Resolution;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.core.model.network.potential.operation.Marginalization;
import org.openmarkov.core.model.network.potential.operation.SumOutVariable;
import org.openmarkov.core.model.network.type.NetworkType;
import org.openmarkov.inference.variableElimination.ChanceVariableElimination;
import org.openmarkov.inference.variableElimination.DecisionVariableElimination;

public abstract class DANEvaluation extends Resolution {
	
	/**
	 * These two attributes are the result of the evaluation
	 */
	private TablePotential probability;
	private TablePotential utility;
	
	
	/**
	 * These two attributes are used for storing the results of evaluating the children in a decomposition scheme
	 * The i-th element of each list corresponds to the result of the evaluation of the i-th child
	 */
	protected List<TablePotential> childrenProbability; 
	protected List<TablePotential> childrenUtility;

	public void setProbability(TablePotential probability) {
		if (probability == null){
			probability = DiscretePotentialOperations.createUnityProbabilityPotential();
		}
		this.probability = probability;
	}

	public void setUtility(TablePotential utility) {
		if (utility.getCriterion()==null){
			utility.setCriterion(this.probNet.getDecisionCriteria().get(0));			
		}
		this.utility = utility;
	}

	public void setProbabilityAndUtilityFromEvaluation(DANEvaluation eval) {
		try {
			setProbability(eval.getProbability());
			setUtility(eval.getUtility());
		} catch (IncompatibleEvidenceException | UnexpectedInferenceException e) {
			e.printStackTrace();
		}

	}

	public DANEvaluation(ProbNet probNet) throws NotEvaluableNetworkException {
		super(probNet);
		childrenProbability = new ArrayList<>();
		childrenUtility = new ArrayList<>();
	}

	@Override
	public TablePotential getProbability() throws IncompatibleEvidenceException, UnexpectedInferenceException {
		return probability;
	}

	@Override
	public TablePotential getUtility() throws UnexpectedInferenceException {
		return utility;
	}

	@Override
	public Potential getOptimalPolicy(Variable decisionVariable) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public HashMap<Variable, Potential> getOptimalPolicies() {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	protected List<PNConstraint> initializeAdditionalConstraints() {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	protected List<NetworkType> initializeNetworkTypesApplicable() {
		// TODO Auto-generated method stub
		return null;
	}

	/**
	 * @param x
	 * @param probabilityPotentials
	 * @param utilityPotentials
	 *            It eliminates the variable 'x' from the sets of 'probability'
	 *            and 'utility' potentials (as in a variable-elimination
	 *            scheme). The result of the method are a probability and
	 *            utility potential that are stored in the attributes
	 *            "probability" and "utility" respectively.
	 */
	/*protected void eliminateChanceVariableOld(ProbNet dan,Variable x, List<TablePotential> probabilityPotentials,
			List<TablePotential> utilityPotentials) {
		TablePotential probProduct = DiscretePotentialOperations.multiply(probabilityPotentials);
		Marginalization marginalization = new SumOutVariable(x, Arrays.asList(probProduct));
		TablePotential marginalizationProbProduct = marginalization.getProbability();
		TablePotential factorProduct;
		TablePotential newProbability;
		boolean isZeroProbability = false;
		if (marginalizationProbProduct!=null) {
			newProbability = marginalizationProbProduct;
			if (!hasZero(newProbability)){
				factorProduct = DiscretePotentialOperations.divide(probProduct, newProbability);
			}
			else{
				factorProduct = DiscretePotentialOperations.createOneValuePotential(PotentialRole.CONDITIONAL_PROBABILITY, 0.0);
				isZeroProbability = true;
			}
		} else {
			newProbability = DiscretePotentialOperations.createUnityProbabilityPotential();
			factorProduct = probProduct;
		}
		setProbability(newProbability);
		TablePotential newUtility;
		if (!isZeroProbability){
			List<TablePotential> auxCollPots = new ArrayList<>();
			auxCollPots.add(factorProduct);
			auxCollPots.addAll(utilityPotentials);
			newUtility = (new SumOutVariable(x,auxCollPots)).getUtility();
			newUtility.setPotentialRole(PotentialRole.UNSPECIFIED);
		}
		else{
			newUtility = DiscretePotentialOperations.createZeroUtilityPotential(dan);
		}
		setUtility(newUtility);
	}*/
	
	/**
	 * @param x
	 * @param probabilityPotentials
	 * @param utilityPotentials
	 *            It eliminates the variable 'x' from the sets of 'probability'
	 *            and 'utility' potentials (as in a variable-elimination
	 *            scheme). The result of the method are a probability and
	 *            utility potential that are stored in the attributes
	 *            "probability" and "utility" respectively.
	 */
	protected void eliminateChanceVariable(ProbNet dan,Variable x, List<TablePotential> probabilityPotentials,
			List<TablePotential> utilityPotentials) {
		ChanceVariableElimination elimination = null;
		try {
			elimination = new ChanceVariableElimination(x,probabilityPotentials,utilityPotentials);
		} catch (CostEffectivenessException e) {
			e.printStackTrace();
		}
		setProbability(elimination.getMarginalProbability());
		setUtility(DiscretePotentialOperations.sum(elimination.getUtilityPotentials()));
	}
	
	private static boolean hasZero(TablePotential potential){
		double[] values = potential.values;
		boolean isZero = false;
		for (int i=0; i< values.length  && !isZero;i++){
			isZero = values[i]==0;			
		}
		return isZero;
	}

	protected void maximizeAndSetUtility(ProbNet dan, Variable rootDecision, TablePotential probability, List<TablePotential> conditionedUtilityPotentials) {
		
		DecisionVariableElimination elimination = null;
		try {
			elimination = new DecisionVariableElimination(rootDecision,Arrays.asList(probability),conditionedUtilityPotentials);
		} catch (PotentialOperationException e) {
			e.printStackTrace();
		}
		
		TablePotential newUtilityPotential = elimination.getUtility();
		if (newUtilityPotential == null) {
			newUtilityPotential = DiscretePotentialOperations.createZeroUtilityPotential(dan);
		}
		setProbability(elimination.getProjectedProbability());
		setUtility(newUtilityPotential);
	}

	/**
	 * @param dan 
	 * @param d
	 *            First, it conditions on 'd' the sets 'probabilityPotentials'
	 *            and 'utilityPotentials'. Second, it maximizes over 'd' the
	 *            resulting potentials. Third, it stores the resulting
	 *            probability and utility potentials in the corresponding
	 *            attributes of the object.
	 */
	protected void conditionMaximizeAndSetProbabilityAndUtility(ProbNet dan, Variable d) {
		// We take the probability of any of the children, as it should be equal
		setProbability(childrenProbability.get(0));
		List<TablePotential> conditionedUtilityPotentials = null;
		try {
			conditionedUtilityPotentials = DANOperations.conditionPotentials(childrenUtility, d);
		} catch (NonProjectablePotentialException | WrongCriterionException e) {
			e.printStackTrace();
		}
		maximizeAndSetUtility(dan,d, childrenProbability.get(0),conditionedUtilityPotentials);
	}

	/**
	 * @param x Variable
	 * This method...:
	 * First, it conditions on Vaiable 'x' the sets 'probabilityPotentials' and 'utilityPotentials'.
	 * Second, it marginalizes 'x' out of the resulting potentials of the first step.
	 * Third, it stores the resulting probability and utility potentials in the corresponding attributes.
	 */
	protected void conditionEliminateChanceAndSetProbabilityAndUtility(ProbNet dan,Variable x) {
		List<TablePotential> conditionedProbabilityPotentials = null;
		List<TablePotential> conditionedUtilityPotentials = null;
		try {
			conditionedProbabilityPotentials = DANOperations.conditionPotentials(childrenProbability, x);
			conditionedUtilityPotentials = DANOperations.conditionPotentials(childrenUtility, x);
		} catch (NonProjectablePotentialException | WrongCriterionException e1) {
			e1.printStackTrace();
		}
		eliminateChanceVariable(dan, x, conditionedProbabilityPotentials, conditionedUtilityPotentials);
	}
	
	protected void addResultsOfChildEvaluation(DANEvaluation auxEval) {
		try {
			childrenProbability.add(auxEval.getProbability());
			childrenUtility.add(auxEval.getUtility());
		} catch (IncompatibleEvidenceException | UnexpectedInferenceException e) {
			e.printStackTrace();
		}					
	}
	
	public static boolean hasIncorrectProbability(TablePotential pot) {
		boolean isCorrect = true;
		if (pot != null) {
			double[] values = pot.values;
			for (int i = 0; i < values.length && isCorrect; i++) {
				double value = values[i];
				isCorrect = value >= 0.0 && value <= 1.0;
			}
		}
		return !isCorrect;
	}
	
	public static boolean containsValue(TablePotential pot,double v) {
		boolean containsValue = false;
		if (pot != null) {
			double[] values = pot.values;
			for (int i = 0; i < values.length && !containsValue; i++) {
				containsValue = values[i]==v;
			}
		}
		return containsValue;
	}
}

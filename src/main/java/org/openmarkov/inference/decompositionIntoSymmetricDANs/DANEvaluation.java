package org.openmarkov.inference.decompositionIntoSymmetricDANs;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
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
import org.openmarkov.core.model.network.type.NetworkType;

public abstract class DANEvaluation extends Resolution {
	protected TablePotential probability;
	protected TablePotential utility;

	public void setProbability(TablePotential probability) {
		if (probability == null){
			probability = DANOperations.createUnityProbabilityPotential();
		}
		this.probability = probability;
	}

	public void setUtility(TablePotential utility) {
		if (utility.getCriterion()==null){
			utility.setCriterion(this.probNet.getDecisionCriteria().get(0));
			/*System.out.println("Invokation of setUtility is only correct if the input paramenter is a utility parameter, i.e., its " +
					"criterion is different from null.");*/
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
	protected void eliminateChanceVariable(ProbNet dan,Variable x, List<TablePotential> probabilityPotentials,
			List<TablePotential> utilityPotentials) {
		TablePotential probProduct = DiscretePotentialOperations.multiply(probabilityPotentials);
		List<TablePotential> sumOutResult = DiscretePotentialOperations.sumOutVariable(x, Arrays.asList(probProduct));
		TablePotential factorProduct;
		TablePotential newProbability;
		boolean isZeroProbability = false;
		if (sumOutResult.size() > 0) {
			newProbability = sumOutResult.get(0);
			if (!hasZero(newProbability)){
				factorProduct = DiscretePotentialOperations.divide(probProduct, newProbability);
			}
			else{
				factorProduct = DANOperations.createOneValuePotential(PotentialRole.CONDITIONAL_PROBABILITY, 0.0);
				isZeroProbability = true;
			}
		} else {
			newProbability = DANOperations.createUnityProbabilityPotential();
			factorProduct = probProduct;
		}
		setProbability(newProbability);
		TablePotential newUtility;
		if (!isZeroProbability){
			List<TablePotential> auxCollPots = new ArrayList<>();
			auxCollPots.add(factorProduct);
			auxCollPots.addAll(utilityPotentials);
			List<TablePotential> sumOutUtilResult = DiscretePotentialOperations.sumOutVariable(x, auxCollPots);
			newUtility = DANOperations.sumUtilityPotentials(dan,sumOutUtilResult);
			newUtility.setPotentialRole(PotentialRole.UNSPECIFIED);
		}
		else{
			newUtility = DANOperations.createZeroUtilityPotential(dan);
		}
		setUtility(newUtility);
	}
	
	private static boolean hasZero(TablePotential potential){
		double[] values = potential.values;
		boolean isZero = false;
		for (int i=0; i< values.length  && !isZero;i++){
			isZero = values[i]==0;			
		}
		return isZero;
	}

	protected void maximizeAndSetUtility(ProbNet dan, Variable rootDecision, List<TablePotential> conditionedUtilityPotentials) {
		List<TablePotential> maxResult = DiscretePotentialOperations.maxOutVariable(rootDecision,
				conditionedUtilityPotentials);
		TablePotential newUtilityPotential = DANOperations.sumUtilityPotentials(dan,maxResult);
		if (newUtilityPotential == null) {
			newUtilityPotential = DANOperations.createZeroUtilityPotential(dan);
		}
		setUtility(newUtilityPotential);
	}

	/**
	 * @param dan 
	 * @param probabilityPotentials
	 * @param utilityPotentials
	 * @param d
	 *            First, it conditions on 'd' the sets 'probabilityPotentials'
	 *            and 'utilityPotentials'. Second, it maximizes over 'd' the
	 *            resulting potentials. Third, it stores the resulting
	 *            probability and utility potentials in the corresponding
	 *            attributes of the object.
	 */
	protected void conditionMaximizeAndSetProbabilityAndUtility(ProbNet dan, List<TablePotential> probabilityPotentials,
			List<TablePotential> utilityPotentials, Variable d) {
		setProbability(probabilityPotentials.get(0));
		List<TablePotential> conditionedUtilityPotentials = null;
		try {
			conditionedUtilityPotentials = DANOperations.conditionPotentials(utilityPotentials, d);
		} catch (NonProjectablePotentialException | WrongCriterionException e) {
			e.printStackTrace();
		}
		maximizeAndSetUtility(dan,d, conditionedUtilityPotentials);
	}

	/**
	 * @param probabilityPotentials
	 * @param utilityPotentials
	 * @param x
	 *            Variable First, it conditions on 'x' the sets
	 *            'probabilityPotentials' and 'utilityPotentials'. Second, it
	 *            marginalizes 'x' out of the resulting potentials. Third, it
	 *            stores the resulting probability and utility potentials in the
	 *            corresponding attributes of the object.
	 */
	protected void conditionEliminateChanceAndSetProbabilityAndUtility(ProbNet dan,List<TablePotential> probabilityPotentials,
			List<TablePotential> utilityPotentials, Variable x) {
		List<TablePotential> conditionedProbabilityPotentials = null;
		List<TablePotential> conditionedUtilityPotentials = null;
		try {
			conditionedProbabilityPotentials = DANOperations.conditionPotentials(probabilityPotentials, x);
			conditionedUtilityPotentials = DANOperations.conditionPotentials(utilityPotentials, x);
		} catch (NonProjectablePotentialException | WrongCriterionException e1) {
			e1.printStackTrace();
		}
		eliminateChanceVariable(dan, x, conditionedProbabilityPotentials, conditionedUtilityPotentials);
	}

}

/*
 * Copyright (c) CISIAD, UNED, Spain,  2018. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.decompositionIntoSymmetricDANs;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.inference.tasks.Evaluation;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.potential.TablePotential;
public abstract class DANEvaluation extends DANInferenceProcess implements Evaluation {
	


	public DANEvaluation(ProbNet network) throws NotEvaluableNetworkException {
		super(network);	
	}

	
	public TablePotential getProbability() throws IncompatibleEvidenceException, UnexpectedInferenceException,
			NotEvaluableNetworkException {
		return probability;
	}


	public TablePotential getUtility() {
		return utility;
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

	public static boolean containsValue(TablePotential pot, double v) {
		boolean containsValue = false;
		if (pot != null) {
			double[] values = pot.values;
			for (int i = 0; i < values.length && !containsValue; i++) {
				containsValue = values[i] == v;
			}
		}
		return containsValue;
	}
}

/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.decompositionIntoSymmetricDANs;

import java.util.List;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.inference.tasks.Evaluation;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.TablePotential;

public abstract class DANEvaluation extends DANInferenceProcess implements Evaluation {

	public DANEvaluation(ProbNet network) throws NotEvaluableNetworkException {
		super(network);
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


	public TablePotential getProbability()
			throws IncompatibleEvidenceException, UnexpectedInferenceException, NotEvaluableNetworkException {
		return probability;
	}

	public TablePotential getUtility() {
		return utility;
	}
	
	protected List<Variable> getAlwaysObservedVariables(ProbNet dan, List<Variable> conditioningVariablesList,
			EvidenceCase evidenceCase){
		return DANOperations.getAlwaysObservedVariables(dan, conditioningVariablesList, evidenceCase);
		
	}
}

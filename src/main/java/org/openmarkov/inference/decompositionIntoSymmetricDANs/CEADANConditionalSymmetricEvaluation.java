/*
 * Copyright (c) CISIAD, UNED, Spain, 2018. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.decompositionIntoSymmetricDANs;

import java.util.List;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.inference.variableElimination.tasks.VECEAnalysis;

public class CEADANConditionalSymmetricEvaluation extends CEADANEvaluation {

	public CEADANConditionalSymmetricEvaluation(ProbNet dan) {
		super(dan);
		// TODO Auto-generated constructor stub
	}

	public CEADANConditionalSymmetricEvaluation(ProbNet dan, List<Variable> conditioningVariables,
			EvidenceCase evidenceCase) {	
			super(dan);
			VECEAnalysis ver = null;
			TablePotential probability = null;
			TablePotential utility = null;
			boolean callInference = true;
			try {
				ver = new VECEAnalysis(dan);
				ver.setPreResolutionEvidence(DANOperations.translateEvidenceTo(dan,evidenceCase));
				ver.setConditioningVariables(conditioningVariables);
			} catch (NotEvaluableNetworkException 
					| UnexpectedInferenceException e) {
				e.printStackTrace();
			} catch (IncompatibleEvidenceException e) {
				probability = DiscretePotentialOperations.createZeroProbabilityPotential();
				utility = DiscretePotentialOperations.createZeroUtilityPotential(dan);
				callInference = false;
			} catch (Exception e) {
				e.printStackTrace();
			}
			
			if (callInference){
				try {
					probability = ver.getProbability();
					utility = ver.getUtility();
				} catch (IncompatibleEvidenceException | UnexpectedInferenceException | NotEvaluableNetworkException e) {
					e.printStackTrace();
				}
			}
			setProbability(probability);
			setUtility(utility); 
	}
	
	
	
}

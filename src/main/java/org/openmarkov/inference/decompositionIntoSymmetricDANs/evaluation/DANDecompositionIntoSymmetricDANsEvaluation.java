/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.decompositionIntoSymmetricDANs.evaluation;

import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.inference.decompositionIntoSymmetricDANs.core.DANDecompositionIntoSymmetricDANsInference;

public class DANDecompositionIntoSymmetricDANsEvaluation extends DANEvaluation {

	public DANDecompositionIntoSymmetricDANsEvaluation(ProbNet network) {
		try {
			inferenceProcess = new DANDecompositionIntoSymmetricDANsInference(network,false);
		} catch (NotEvaluableNetworkException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}

	public DANDecompositionIntoSymmetricDANsEvaluation(ProbNet probNet, EvidenceCase evidenceCase) {
		try {
			inferenceProcess = new DANDecompositionIntoSymmetricDANsInference(probNet,evidenceCase,false);
		} catch (NotEvaluableNetworkException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}


}

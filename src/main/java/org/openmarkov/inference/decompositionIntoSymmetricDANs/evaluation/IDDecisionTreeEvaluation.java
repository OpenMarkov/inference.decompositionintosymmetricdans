package org.openmarkov.inference.decompositionIntoSymmetricDANs.evaluation;

import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.inference.decompositionIntoSymmetricDANs.core.IDDecisionTreeInference;

public class IDDecisionTreeEvaluation extends DANDecisionTreeEvaluation {

		
	public IDDecisionTreeEvaluation(ProbNet network, boolean computeDecisionTreeForGUI) {
		try {
			inferenceProcess = new IDDecisionTreeInference(network, computeDecisionTreeForGUI);
		} catch (NotEvaluableNetworkException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}

	public IDDecisionTreeEvaluation(ProbNet probNet, EvidenceCase evidenceCase) {
		try {
			inferenceProcess = new IDDecisionTreeInference(probNet, evidenceCase);
		} catch (NotEvaluableNetworkException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}

	public IDDecisionTreeEvaluation(ProbNet probNet, int depth, boolean computeDecisionTreeForGUI) {
		try {
			inferenceProcess = new IDDecisionTreeInference(probNet, depth, computeDecisionTreeForGUI);
		} catch (NotEvaluableNetworkException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}

}

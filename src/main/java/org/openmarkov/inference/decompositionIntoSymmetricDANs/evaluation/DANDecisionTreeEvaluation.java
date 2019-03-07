package org.openmarkov.inference.decompositionIntoSymmetricDANs.evaluation;

import org.openmarkov.core.dt.DecisionTreeNode;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.inference.decompositionIntoSymmetricDANs.core.DecisionTreeComputation;
import org.openmarkov.inference.decompositionIntoSymmetricDANs.core.DANDecisionTreeInference;

public class DANDecisionTreeEvaluation extends DANEvaluation implements DecisionTreeComputation {

	public DANDecisionTreeEvaluation(ProbNet network, boolean computeDecisionTreeForGUI) {
		try {
			inferenceProcess = new DANDecisionTreeInference(network, computeDecisionTreeForGUI, false);
		} catch (NotEvaluableNetworkException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}

	public DANDecisionTreeEvaluation(ProbNet probNet, EvidenceCase evidenceCase) {
		try {
			inferenceProcess = new DANDecisionTreeInference(probNet, evidenceCase, false);
		} catch (NotEvaluableNetworkException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}

	
	public DANDecisionTreeEvaluation() {
		// TODO Auto-generated constructor stub
	}

	public DANDecisionTreeEvaluation(ProbNet probNet, int depth, boolean computeDecisionTreeForGUI) {
		try {
			inferenceProcess = new DANDecisionTreeInference(probNet, depth, computeDecisionTreeForGUI, false);
		} catch (NotEvaluableNetworkException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}

	@Override
	public DecisionTreeNode getDecisionTree() {		
		return ((DecisionTreeComputation)inferenceProcess).getDecisionTree();
	}

}

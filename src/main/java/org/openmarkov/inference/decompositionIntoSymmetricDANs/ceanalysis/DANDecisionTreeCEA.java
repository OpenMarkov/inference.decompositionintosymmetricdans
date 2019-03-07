package org.openmarkov.inference.decompositionIntoSymmetricDANs.ceanalysis;

import org.openmarkov.core.dt.DecisionTreeNode;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.inference.decompositionIntoSymmetricDANs.core.DecisionTreeComputation;
import org.openmarkov.inference.decompositionIntoSymmetricDANs.core.DANDecisionTreeInference;

public class DANDecisionTreeCEA extends DANCEAnalysis implements DecisionTreeComputation {
	
	public DANDecisionTreeCEA(ProbNet probNet) {
		try {
			inferenceProcess = new DANDecisionTreeInference(probNet, true);
		} catch (NotEvaluableNetworkException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}

	public DANDecisionTreeCEA(ProbNet network, boolean computeDTForGUI) {
		try {
			inferenceProcess = new DANDecisionTreeInference(network,computeDTForGUI,true);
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

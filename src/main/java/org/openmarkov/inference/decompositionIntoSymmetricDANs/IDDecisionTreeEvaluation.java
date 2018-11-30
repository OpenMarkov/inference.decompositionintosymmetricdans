package org.openmarkov.inference.decompositionIntoSymmetricDANs;

import java.util.List;

import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;

public class IDDecisionTreeEvaluation extends DANDecisionTreeEvaluation {

	public IDDecisionTreeEvaluation(ProbNet probNet) throws NotEvaluableNetworkException {
		super(probNet);
		// TODO Auto-generated constructor stub
	}
	
	public IDDecisionTreeEvaluation(ProbNet probNet, int treeDepth) throws NotEvaluableNetworkException {
		super(probNet,treeDepth);
		// TODO Auto-generated constructor stub
	}

	@Override
	protected List<Variable> getAlwaysObservedVariables(ProbNet dan, List<Variable> conditioningVariablesList,
			EvidenceCase evidenceCase) {
		return DANOperations.getVariablesObservedByFirstDecision(dan, conditioningVariablesList, evidenceCase);
	}
	
	

}

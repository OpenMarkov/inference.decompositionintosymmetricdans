/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.decompositionIntoSymmetricDANs;

import java.util.List;

import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;

public class IDDecisionTreeEvaluation extends DANDecisionTreeEvaluation {

	public IDDecisionTreeEvaluation(ProbNet probNet, boolean computeDecisionTreeForGUI) throws NotEvaluableNetworkException {
		super(probNet, computeDecisionTreeForGUI);
		// TODO Auto-generated constructor stub
	}
	
	public IDDecisionTreeEvaluation(ProbNet probNet, int treeDepth, boolean computeDecisionTreeForGUI) throws NotEvaluableNetworkException {
		super(probNet,treeDepth, computeDecisionTreeForGUI);
		// TODO Auto-generated constructor stub
	}

	@Override
	protected List<Variable> getAlwaysObservedVariables(ProbNet dan, List<Variable> conditioningVariablesList,
			EvidenceCase evidenceCase) {
		return DANOperations.getVariablesObservedByFirstDecision(dan, conditioningVariablesList, evidenceCase);
	}
	
	

}

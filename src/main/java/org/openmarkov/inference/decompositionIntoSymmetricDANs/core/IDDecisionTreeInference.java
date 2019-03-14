/*
 * Copyright (c) CISIAD, UNED, Spain,  2019. Licensed under the GPLv3 licence
 * Unless required by applicable law or agreed to in writing,
 * this code is distributed on an "AS IS" basis,
 * WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.decompositionIntoSymmetricDANs.core;

import java.util.List;

import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;

public class IDDecisionTreeInference extends DANDecisionTreeInference {

	public IDDecisionTreeInference(ProbNet probNet, boolean computeDecisionTreeForGUI) throws NotEvaluableNetworkException {
		super(probNet, computeDecisionTreeForGUI);
		// TODO Auto-generated constructor stub
	}
	
	public IDDecisionTreeInference(ProbNet probNet, int treeDepth, boolean computeDecisionTreeForGUI) throws NotEvaluableNetworkException {
		super(probNet,treeDepth, computeDecisionTreeForGUI,false);
	}
	

	public IDDecisionTreeInference(ProbNet probNet, EvidenceCase evidenceCase) throws NotEvaluableNetworkException {
		super(probNet, evidenceCase, false);
	}
	
	public IDDecisionTreeInference(ProbNet probNet, int treeDepth, boolean computeDecisionTreeForGUI, EvidenceCase evidenceCase) throws NotEvaluableNetworkException {
		super(probNet,evidenceCase,treeDepth, computeDecisionTreeForGUI,false);
	}

	@Override
	protected List<Variable> getAlwaysObservedVariables(ProbNet dan, List<Variable> conditioningVariablesList,
			EvidenceCase evidenceCase) {
		return DANOperations.getVariablesObservedByFirstDecision(dan, conditioningVariablesList, evidenceCase);
	}
	
	

}

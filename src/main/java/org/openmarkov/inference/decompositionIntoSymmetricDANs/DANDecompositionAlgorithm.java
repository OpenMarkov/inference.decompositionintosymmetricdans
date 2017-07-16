package org.openmarkov.inference.decompositionIntoSymmetricDANs;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.model.network.*;
import org.openmarkov.inference.tasks.VariableElimination.VEResolution;
//import org.openmarkov.io.probmodel.PGMXWriter;


import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class DANDecompositionAlgorithm extends DANExactAlgorithm {
	
	List<Variable> conditioningVariables;
	private List<Variable> newConditioningVariables;
	private List<Variable> asymmetricObservedVariables;
	private List<Variable> symmetricObservedVariables;

	    
    public DANDecompositionAlgorithm(List<Variable> conditioningVariablesParam) {
    	this.conditioningVariables = conditioningVariablesParam;
    	
	}	

	public DANDecompositionAlgorithm() {
		this(null);
	}

	public DANEvaluationOutput conditionalSymmetricEvaluation(ProbNet dan, List<Variable> conditioningVariables, EvidenceCase evidenceCase){
		VEResolution ver = null;
		try {
			ver = new VEResolution(dan,evidenceCase,conditioningVariables);
		} catch (NotEvaluableNetworkException | IncompatibleEvidenceException
				| UnexpectedInferenceException e) {
			e.printStackTrace();
		}
		DANEvaluationOutput danEval = new DANEvaluationOutput();
		try {
			danEval.setProbability(Arrays.asList(ver.getProbability()));
		} catch (IncompatibleEvidenceException | UnexpectedInferenceException e) {
			e.printStackTrace();
		}
		try {
			danEval.setUtility(Arrays.asList(ver.getUtility()));
		} catch (UnexpectedInferenceException e) {
			e.printStackTrace();
		}
		return danEval;    	
    }
    
    protected void initializeSetsOfVariables(ProbNet dan, EvidenceCase evidenceCase){
    	super.initializeSetsOfVariables(dan,evidenceCase);
	    if (conditioningVariables!=null){
	       	alwaysObservedVariables.removeAll(conditioningVariables);
	    }
	    
	    asymmetricObservedVariables = DANOperations.getAsymmetricObservableVariables(dan);
        symmetricObservedVariables = new ArrayList<>();
        symmetricObservedVariables.addAll(alwaysObservedVariables);
        symmetricObservedVariables.removeAll(asymmetricObservedVariables);
        newConditioningVariables = join(conditioningVariables,symmetricObservedVariables);
	}

	@Override
	protected boolean noMoreBranching(ProbNet dan, EvidenceCase evidenceCase) {
		return DANOperations.isSymmetric(dan,evidenceCase);
	}


	@Override
	protected DANEvaluationOutput evaluateWithoutBranching(ProbNet dan,
			EvidenceCase evidenceCase) {
		return conditionalSymmetricEvaluation(dan,newConditioningVariables,evidenceCase);
	}

	
	@Override
	protected List<Variable> getVariablesThatCanBeBranched() {
		return asymmetricObservedVariables;
	}

	@Override
	protected DANEvaluationOutput executeFinalizationOperations(DANEvaluationOutput danOutput) {
		for (Variable auxSymVariable: symmetricObservedVariables){        	
	       	danOutput = operateChanceVariableElimination(auxSymVariable, danOutput);
	    }
		return danOutput;
	}

	@Override
	protected DANExactAlgorithm createInstanceChildOfAlgorithm() {
		return new DANDecompositionAlgorithm(newConditioningVariables);		
	}

}

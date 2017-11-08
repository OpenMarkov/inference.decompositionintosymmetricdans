package org.openmarkov.inference.decompositionIntoSymmetricDANs;

import java.util.List;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.inference.tasks.VariableElimination.VEResolution;

public class DANConditionalSymmetricEvaluationAlgorithm extends DANEvaluationAlgorithm {
		
	public DANConditionalSymmetricEvaluationAlgorithm(ProbNet dan, List<Variable> conditioningVariables, EvidenceCase evidenceCase) throws NotEvaluableNetworkException{
		super(dan);
		VEResolution ver = null;
		try {
			ver = new VEResolution(dan,evidenceCase,conditioningVariables);
		} catch (NotEvaluableNetworkException | IncompatibleEvidenceException
				| UnexpectedInferenceException e) {
			e.printStackTrace();
		}
		try {
			setProbability(ver.getProbability());
		} catch (IncompatibleEvidenceException | UnexpectedInferenceException e) {
			e.printStackTrace();
		}
		try {
			setUtility(ver.getUtility());
		} catch (UnexpectedInferenceException e) {
			e.printStackTrace();
		} 	
    }
}

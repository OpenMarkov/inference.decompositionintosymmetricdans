package org.openmarkov.inference.decompositionIntoSymmetricDANs;

import java.util.List;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.inference.tasks.VariableElimination.VEResolution;

public class DANConditionalSymmetricEvaluation extends DANEvaluation {
		
	public DANConditionalSymmetricEvaluation(ProbNet dan, List<Variable> conditioningVariables, EvidenceCase evidenceCase) throws NotEvaluableNetworkException{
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
			TablePotential evalUtility = ver.getUtility();
			setUtility(evalUtility);
		} catch (UnexpectedInferenceException e) {
			e.printStackTrace();
		} 	
    }	
}

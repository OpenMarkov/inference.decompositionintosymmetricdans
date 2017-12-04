package org.openmarkov.inference.decompositionIntoSymmetricDANs;

import java.util.List;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.inference.tasks.VariableElimination.VEResolution;

public class DANConditionalSymmetricEvaluation extends DANEvaluation {
		
	public DANConditionalSymmetricEvaluation(ProbNet dan, List<Variable> conditioningVariables, EvidenceCase evidenceCase) throws NotEvaluableNetworkException{
		super(dan);
		VEResolution ver = null;
		TablePotential probability = null;
		TablePotential utility = null;
		boolean callInference = true;
		try {
			ver = new VEResolution(dan,DANOperations.translateEvidenceTo(dan,evidenceCase),conditioningVariables);
		} catch (NotEvaluableNetworkException 
				| UnexpectedInferenceException e) {
			e.printStackTrace();
		} catch (IncompatibleEvidenceException e) {
			probability = DiscretePotentialOperations.createOneValuePotential(PotentialRole.CONDITIONAL_PROBABILITY,0.0);
			utility = DiscretePotentialOperations.createZeroUtilityPotential(dan);
			callInference = false;
		} catch (Exception e) {
			e.printStackTrace();
		}
		
		if (callInference){
			try {
				probability = ver.getProbability();
				utility = ver.getUtility();
			} catch (IncompatibleEvidenceException | UnexpectedInferenceException e) {
				e.printStackTrace();
			}
		}
		setProbability(probability);
		setUtility(utility); 	
    }	
}

package org.openmarkov.inference.decompositionIntoSymmetricDANs;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.inference.tasks.Resolution;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.core.model.network.type.NetworkType;

public class DANEvaluation extends Resolution {
	protected TablePotential probability;
	protected TablePotential utility;

	public void setProbability(TablePotential probability) {
		this.probability = probability;
	}

	public void setUtility(TablePotential utility) {
		this.utility = utility;
	}
	
	public void setProbabilityAndUtilityFromEvaluation(DANEvaluation eval){
		try {
			setProbability(eval.getProbability());
			setUtility(eval.getUtility());
		} catch (IncompatibleEvidenceException | UnexpectedInferenceException e) {
			e.printStackTrace();
		}
		
	}
	

	public DANEvaluation(ProbNet probNet) throws NotEvaluableNetworkException {
		super(probNet);
	}

	@Override
	public TablePotential getProbability() throws IncompatibleEvidenceException, UnexpectedInferenceException {
		return probability;
	}

	@Override
	public TablePotential getUtility() throws UnexpectedInferenceException {
		return utility;
	}

	@Override
	public Potential getOptimalPolicy(Variable decisionVariable) {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public HashMap<Variable, Potential> getOptimalPolicies() {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	protected List<PNConstraint> initializeAdditionalConstraints() {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	protected List<NetworkType> initializeNetworkTypesApplicable() {
		// TODO Auto-generated method stub
		return null;
	}
	
	
	
	protected void eliminateChanceVariable(Variable x, List<TablePotential> probabilityPotentials,
			List<TablePotential> utilityPotentials) {
		TablePotential probProduct = DiscretePotentialOperations.multiply(probabilityPotentials);
		List<TablePotential> sumOutResult = DiscretePotentialOperations.sumOutVariable(x, Arrays.asList(probProduct));
		TablePotential factorProduct;
		if (sumOutResult.size() > 0) {
			TablePotential newProb = sumOutResult.get(0);
			setProbability(newProb);
			factorProduct = DiscretePotentialOperations.divide(probProduct, newProb);
		} else {
			factorProduct = probProduct;
		}
		List<TablePotential> auxCollPots = new ArrayList<>();
		auxCollPots.add(factorProduct);
		auxCollPots.addAll(utilityPotentials);
		List<TablePotential> sumOutUtilResult = DiscretePotentialOperations.sumOutVariable(x, auxCollPots);
		setUtility(DANOperations.firstUtilityPotential(sumOutUtilResult));
	}

}

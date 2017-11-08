package org.openmarkov.inference.decompositionIntoSymmetricDANs;

import java.util.HashMap;
import java.util.List;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.inference.tasks.Resolution;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.constraint.PNConstraint;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.type.NetworkType;

public class DANEvaluationAlgorithm extends Resolution {
	TablePotential probability;
	TablePotential utility;

	public void setProbability(TablePotential probability) {
		this.probability = probability;
	}

	public void setUtility(TablePotential utility) {
		this.utility = utility;
	}

	public DANEvaluationAlgorithm(ProbNet probNet) throws NotEvaluableNetworkException {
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

}

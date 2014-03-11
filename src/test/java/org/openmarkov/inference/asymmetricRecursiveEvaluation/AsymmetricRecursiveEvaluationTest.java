package org.openmarkov.inference.asymmetricRecursiveEvaluation;

import junit.framework.Assert;

import org.junit.Before;
import org.junit.Test;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.model.network.NetsFactory;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.potential.TablePotential;

public class AsymmetricRecursiveEvaluationTest {
	
	@Before
	public void setUp() throws Exception {
	}

	@Test
	public void testDiabetesDAN() throws NodeNotFoundException, IncompatibleEvidenceException,
			UnexpectedInferenceException, NotEvaluableNetworkException {

		ProbNet diabetesDAN = NetsFactory.buildDiabetesDAN();
		AsymmetricRecursiveEvaluation recursiveEvaluation = new AsymmetricRecursiveEvaluation(diabetesDAN);
		TablePotential globalUtility = recursiveEvaluation.getGlobalUtility();
		Assert.assertEquals(9.8261, globalUtility.values[0], 0.0001);
	}		
	
	@Test
	public void testDatingDAN() throws NodeNotFoundException, NotEvaluableNetworkException, IncompatibleEvidenceException, UnexpectedInferenceException {
		ProbNet datingDAN = NetsFactory.buildDatingDAN();
		AsymmetricRecursiveEvaluation recursiveEvaluation = new AsymmetricRecursiveEvaluation(datingDAN);
		TablePotential globalUtility = recursiveEvaluation.getGlobalUtility();
		Assert.assertEquals(9.4076, globalUtility.values[0], 0.0001);
	}
	
	@Test
	public void testReactorDAN() throws NodeNotFoundException, IncompatibleEvidenceException,
			UnexpectedInferenceException, NotEvaluableNetworkException {

		ProbNet diabetesDAN = NetsFactory.buildReactorDAN();
		AsymmetricRecursiveEvaluation recursiveEvaluation = new AsymmetricRecursiveEvaluation(diabetesDAN);
		TablePotential globalUtility = recursiveEvaluation.getGlobalUtility();
		Assert.assertEquals(10.0627, globalUtility.values[0], 0.0001);
	}	
	
	@Test
	public void testNtests() throws NodeNotFoundException, IncompatibleEvidenceException,
			UnexpectedInferenceException, NotEvaluableNetworkException {

		ProbNet nTestsDAN = NetsFactory.buildNTestsDAN(7);
		AsymmetricRecursiveEvaluation recursiveEvaluation = new AsymmetricRecursiveEvaluation(nTestsDAN);
		TablePotential globalUtility = recursiveEvaluation.getGlobalUtility();
	}	
}

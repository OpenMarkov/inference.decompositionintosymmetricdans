package org.openmarkov.inference.decompositionIntoSymmetricDANs;

import junit.framework.Assert;

import java.io.File;
import java.io.Reader;
import java.net.URL;
import java.util.List;

import org.junit.Before;
import org.junit.Test;
import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.factory.DANFactory;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.inference.decompositionIntoSymmetricDANs.DANEvaluationOutput;
import org.openmarkov.inference.decompositionIntoSymmetricDANs.DecompositionAlgorithmArticleCEA.DANEvaluationOutputCEA;
import org.openmarkov.io.probmodel.reader.PGMXReader;
import org.openmarkov.io.probmodel.reader.ReaderFactory;

public class DecompositionAlgorithmArticleTest {
	
	@Before
	public void setUp() throws Exception {
	}

	@Test
	public void testDecideTestDAN() throws IncompatibleEvidenceException, UnexpectedInferenceException, 
			NodeNotFoundException, NotEvaluableNetworkException
	{
		ProbNet decideTestDAN = DANFactory.buildDecideTestDAN();
		long startTime = System.nanoTime();
		DANDecompositionAlgorithm dsd = new DANDecompositionAlgorithm();
		DANEvaluationOutput output = dsd.evaluate(decideTestDAN);
		TablePotential globalUtility = output.getUtility().get(0);
		long ellapsedTime = (System.nanoTime() - startTime) / 1000000;
		System.out.println(" Execution time =" +ellapsedTime);
		Assert.assertEquals(9.3929, globalUtility.values[0], 0.0001);
		//Assert.assertNotNull(recursiveEvaluation.getOptimalStrategy());
	}
	
	@Test
	public void testIDAD1D2() throws Exception {
		try {
			String networkTestName = "ID-A-D1-D2.pgmx";
	    	URL url = getClass().getClassLoader ().getResource (networkTestName);
			File file = new File(url.getPath());
			String absolutePath = file.getAbsolutePath();
			String rootPath = absolutePath.substring(0, absolutePath.length() - networkTestName.length());
			PGMXReader reader = ReaderFactory.getReader("0.5");
			ProbNet probNet = reader.loadProbNet(rootPath + networkTestName);
			
			DecompositionAlgorithmArticleCEA algorithm = new DecompositionAlgorithmArticleCEA();
			DANEvaluationOutputCEA eval = algorithm.evaluateDSD(probNet);
			List<TablePotential> probabilities = eval.getProbability();
			for (TablePotential potential : probabilities) {
				System.out.println(potential);
			}
			List<TablePotential> utilities = eval.getUtility();
			for (TablePotential potential : utilities) {
				System.out.println(potential);
			}
		} catch (Exception e) {
			System.err.println(e.getMessage());
			System.err.println(e.getStackTrace());
		}
	}		
	
	/*@Test
	public void testDiabetesDAN() throws NodeNotFoundException, IncompatibleEvidenceException,
			UnexpectedInferenceException, NotEvaluableNetworkException {

		ProbNet diabetesDAN = DANFactory.buildDiabetesDAN();
		long startTime = System.nanoTime();
		DecompositionAlgorithm recursiveEvaluation = new DecompositionAlgorithm(diabetesDAN);
		TablePotential globalUtility = recursiveEvaluation.getGlobalUtility();
		long ellapsedTime = (System.nanoTime() - startTime) / 1000000;
		System.out.println(" Execution time =" +ellapsedTime);
		Assert.assertEquals(9.8261, globalUtility.values[0], 0.0001);
		Assert.assertNotNull(recursiveEvaluation.getOptimalStrategy());
	}		
	
	@Test
	public void testDatingDAN() throws NodeNotFoundException, NotEvaluableNetworkException, IncompatibleEvidenceException, UnexpectedInferenceException {
		ProbNet datingDAN = DANFactory.buildDatingDAN();
		long startTime = System.nanoTime();
		DecompositionAlgorithm recursiveEvaluation = new DecompositionAlgorithm(datingDAN);
		TablePotential globalUtility = recursiveEvaluation.getGlobalUtility();
		long ellapsedTime = (System.nanoTime() - startTime) / 1000000;
		System.out.println(" Execution time =" +ellapsedTime);
		Assert.assertEquals(9.4076, globalUtility.values[0], 0.0001);
		Assert.assertNotNull(recursiveEvaluation.getOptimalStrategy());
	}
	
	@Test
	public void testReactorDAN() throws NodeNotFoundException, IncompatibleEvidenceException,
			UnexpectedInferenceException, NotEvaluableNetworkException {

		ProbNet reactorDAN = DANFactory.buildReactorDAN();
		long startTime = System.nanoTime();
		DecompositionAlgorithm recursiveEvaluation = new DecompositionAlgorithm(reactorDAN);
		TablePotential globalUtility = recursiveEvaluation.getGlobalUtility();
		long ellapsedTime = (System.nanoTime() - startTime) / 1000000;
		System.out.println(" Execution time =" +ellapsedTime);
		Assert.assertEquals(10.0627, globalUtility.values[0], 0.0001);
	}	
	
	@Test
	public void testWooerDAN() throws NodeNotFoundException, IncompatibleEvidenceException,
			UnexpectedInferenceException, NotEvaluableNetworkException {

		ProbNet wooerDAN = DANFactory.buildWooerDAN();
		long startTime = System.nanoTime();
		DecompositionAlgorithm recursiveEvaluation = new DecompositionAlgorithm(wooerDAN);
		TablePotential globalUtility = recursiveEvaluation.getGlobalUtility();
		long ellapsedTime = (System.nanoTime() - startTime) / 1000000;
		System.out.println(" Execution time =" +ellapsedTime);
		Assert.assertEquals(7.73, globalUtility.values[0], 0.0001);
	}	
	
	@Test
	public void testUsedCarBuyerDAN() throws NodeNotFoundException, IncompatibleEvidenceException,
			UnexpectedInferenceException, NotEvaluableNetworkException {

		ProbNet usedCarBuyerDAN = DANFactory.buildUsedCarBuyer();
		long startTime = System.nanoTime();
		DecompositionAlgorithm recursiveEvaluation = new DecompositionAlgorithm(usedCarBuyerDAN);
		TablePotential globalUtility = recursiveEvaluation.getGlobalUtility();
		long ellapsedTime = (System.nanoTime() - startTime) / 1000000;
		System.out.println(" Execution time =" +ellapsedTime);
		Assert.assertEquals(32.96, globalUtility.values[0], 0.0001);
	}
	
	@Test
	public void testMediastiNetDAN() throws NodeNotFoundException, IncompatibleEvidenceException,
			UnexpectedInferenceException, NotEvaluableNetworkException {

		ProbNet mediastiNetDAN = DANFactory.buildMediastinetDAN();
		long startTime = System.nanoTime();
		mediastiNetDAN = BasicOperations.removeSuperValueNodes(mediastiNetDAN, new EvidenceCase());
		DecompositionAlgorithm recursiveEvaluation = new DecompositionAlgorithm(mediastiNetDAN);
		TablePotential globalUtility = recursiveEvaluation.getGlobalUtility();
		long ellapsedTime = (System.nanoTime() - startTime) / 1000000;
		System.out.println(" Execution time =" +ellapsedTime);
		Assert.assertEquals(1.4710368294106826, globalUtility.values[0], 0.000001);
	}	
	
	@Test
	public void testNtests() throws NodeNotFoundException, IncompatibleEvidenceException,
			UnexpectedInferenceException, NotEvaluableNetworkException {

		ProbNet nTestsDAN = DANFactory.buildNTestsDAN(4);
		long startTime = System.nanoTime();
		DecompositionAlgorithm recursiveEvaluation = new DecompositionAlgorithm(nTestsDAN);
		TablePotential globalUtility = recursiveEvaluation.getGlobalUtility();
		long ellapsedTime = (System.nanoTime() - startTime) / 1000000;
		System.out.println(" Execution time =" +ellapsedTime);
	}

	@Test
	public void testTwoPhasesOfTests() throws NodeNotFoundException, IncompatibleEvidenceException,
	UnexpectedInferenceException, NotEvaluableNetworkException {
		ProbNet twoPhasesOfTestsDAN = DANFactory.buildTwoPhasesOfTestsDAN(2);
		DecompositionAlgorithm recursiveEvaluation = new DecompositionAlgorithm(twoPhasesOfTestsDAN);
		TablePotential globalUtility = recursiveEvaluation.getGlobalUtility();

	}*/

}

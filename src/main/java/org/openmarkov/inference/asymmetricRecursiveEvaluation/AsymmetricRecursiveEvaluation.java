/*
 * Copyright 2014 CISIAD, UNED, Spain
 *
 * Licensed under the European Union Public Licence, version 1.1 (EUPL)
 *
 * Unless required by applicable law, this code is distributed
 * on an "AS IS" basis, WITHOUT WARRANTIES OF ANY KIND.
 */

package org.openmarkov.inference.asymmetricRecursiveEvaluation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Stack;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.InvalidStateException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
import org.openmarkov.core.exception.ProbNodeNotFoundException;
import org.openmarkov.core.exception.UnexpectedInferenceException;
import org.openmarkov.core.exception.WrongCriterionException;
import org.openmarkov.core.inference.InferenceAlgorithm;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.graph.Node;
import org.openmarkov.core.model.network.EvidenceCase;
import org.openmarkov.core.model.network.Finding;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.ProbNetOperations;
import org.openmarkov.core.model.network.ProbNode;
import org.openmarkov.core.model.network.State;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.Potential;
import org.openmarkov.core.model.network.potential.PotentialRole;
import org.openmarkov.core.model.network.potential.TablePotential;
import org.openmarkov.core.model.network.potential.operation.DiscretePotentialOperations;
import org.openmarkov.inference.variableElimination.VariableElimination;

public class AsymmetricRecursiveEvaluation extends InferenceAlgorithm{

	private class Scenario
	{
		private List<Variable> variables;
		private List<Integer> states;
		private HashMap<Variable, Integer> map;

		public Scenario(HashMap<Variable, Integer> map)
		{
			this.map = map;	
			this.variables = new ArrayList<>(map.keySet());
			Collections.sort(this.variables);
			this.states = new ArrayList<>(variables.size());
			for(Variable variable : variables)
			{
				states.add(map.get(variable));
			}
		}
		
		public HashMap<Variable, Integer> getMap() {
			return map;
		}

		@Override
		public int hashCode() {
			return variables.hashCode() + 17 * states.hashCode();
		}

		@Override
		public boolean equals(Object obj) {
			if(!(obj instanceof Scenario))
				return false;
			Scenario otherScenario = (Scenario) obj;
			return variables.equals(otherScenario.variables) && states.equals(otherScenario.states);
		}
		
	}
	
	private Map<Variable, Potential> strategy = null;
	private boolean isResolved = false;
	private TablePotential globalUtility = null;
	private Map<Scenario, TablePotential> utilityCache;
	private Map<Scenario, TablePotential> probabilityCache;
	private Map<List<Variable>, ProbNet> networkCache;
	
	public AsymmetricRecursiveEvaluation(ProbNet probNet) throws NotEvaluableNetworkException {
		super(probNet);
		// TODO Auto-generated constructor stub
	}

	@Override
	public Potential getOptimizedPolicy(Variable decisionVariable)
			throws IncompatibleEvidenceException, UnexpectedInferenceException {
		if(!isResolved)
			resolve();
		return strategy.get(decisionVariable);
	}

	@Override
	public Potential getExpectedUtilities(Variable decisionVariable)
			throws IncompatibleEvidenceException, UnexpectedInferenceException {
		if(!isResolved)
			resolve();
		return null;
	}

	@Override
	public TablePotential getGlobalUtility() throws IncompatibleEvidenceException,
			UnexpectedInferenceException {
		if(!isResolved)
			resolve();
		return globalUtility;
	}

	@Override
	public HashMap<Variable, TablePotential> getProbsAndUtilities()
			throws IncompatibleEvidenceException, UnexpectedInferenceException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public HashMap<Variable, TablePotential> getProbsAndUtilities(List<Variable> variablesOfInterest)
			throws IncompatibleEvidenceException, UnexpectedInferenceException {
		// TODO Auto-generated method stub
		return null;
	}

	@Override
	public TablePotential getJointProbability(List<Variable> variables)
			throws IncompatibleEvidenceException, UnexpectedInferenceException {
		// TODO Auto-generated method stub
		return null;
	}
	
	private void resolve() {
		utilityCache = new HashMap<>();
		probabilityCache = new HashMap<>();
		networkCache = new HashMap<>();
		AsymmetryGraphNode root = resolve (probNet, probNet, null);
		globalUtility = root.getExpectedUtility();
		try {
			TablePotential jointProb = root.getEvidenceProbability();
			List<Variable> jointProbVariables = jointProb.getVariables();
			for(Variable variable : jointProbVariables)
			{
				TablePotential conditionalProb = new TablePotential(jointProb);
				DiscretePotentialOperations.normalize(conditionalProb);
				List<TablePotential> potentials = new ArrayList<>();
				potentials.add(conditionalProb);
				potentials.add(globalUtility);
				globalUtility = DiscretePotentialOperations.multiplyAndMarginalize(potentials, variable);
				jointProb = DiscretePotentialOperations.marginalize(jointProb, variable);
			}
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}				
	}
	
    /**
     * Builds a decision tree from a decision analysis network
     * @param probNet
     * @return
     */    
    private AsymmetryGraphNode resolve (ProbNet probNet, ProbNet originalProbNet, AsymmetryGraphNode parentNode)
    {
    	AsymmetryGraphNode root = null;
    	try
    	{
			Scenario scenario = new Scenario(getScenarioMap(probNet, parentNode));
			TablePotential expectedUtility = null;
			if(!utilityCache.containsKey(scenario))
			{

				List<ProbNode> alwaysObservedNodes = ProbNetOperations.getAlwaysObservedVariables (probNet);
				List<Variable> alwaysObservedVariables = ProbNet.getVariables(alwaysObservedNodes);

				if(ProbNetOperations.hasStructuralAsymmetry(probNet) || ProbNetOperations.hasOrderAsymmetry(probNet))
		    	{
		    		List<ProbNode> asymmetricObservedNodes = getAsymmetricObservableNodes(alwaysObservedNodes);
		    		if(!asymmetricObservedNodes.isEmpty())
		    		{
		    			// Calculate optimal tree for all values of the observed node, join them multiplying probability?
		    			List<AsymmetryGraphNode> resolvedStates = new ArrayList<>();
		    			Variable asymmetricObservedVariable = asymmetricObservedNodes.get(0).getVariable();
		    			List<Variable> evidenceVariables = new ArrayList<>();
		    			evidenceVariables.add(asymmetricObservedVariable);
		    			for(Variable variable : alwaysObservedVariables)
		    			{
		    				if(!evidenceVariables.contains(variable))
		    					evidenceVariables.add(variable);
		    			}
						TablePotential newEvidenceProbability = new TablePotential(evidenceVariables, PotentialRole.JOINT_PROBABILITY);
						for(int i=0; i< asymmetricObservedVariable.getNumStates() ; ++i)
						{
							State state = asymmetricObservedVariable.getStates()[i];
							root = new AsymmetryGraphNode(asymmetricObservedVariable, i);
							root.setParent(parentNode);
							
		    				List<Variable> remainingVariablesAfterBranching = getRemainingVariablesAfterBranching(probNet, asymmetricObservedNodes.get(0), state);
		    				Collections.sort(remainingVariablesAfterBranching);
		    				ProbNet nextProbNet = null;
		    				List<ProbNode> revealedNodes = null;
		    				if(!networkCache.containsKey(remainingVariablesAfterBranching))
		    				{
		    					nextProbNet = probNet.copy();
		    					ProbNode asymmetricObservedNode =  nextProbNet.getProbNode(asymmetricObservedVariable);
		    					// Project potentials depending on decision to this particular state
		    					projectPotentials(asymmetricObservedNode, state);
		    					// 	Reveal, apply restrictions and prune model
		    					revealedNodes = applyRestrictionsAndReveal(nextProbNet, asymmetricObservedNode, state);
		    					nextProbNet.removeProbNode(asymmetricObservedNode);
		    					networkCache.put(remainingVariablesAfterBranching, nextProbNet);
		    				}else
		    				{
		    					nextProbNet = networkCache.get(remainingVariablesAfterBranching);
		    					revealedNodes = ProbNetOperations.getAlwaysObservedVariables(nextProbNet);
		    					for(Variable alwaysObservedVariable : alwaysObservedVariables)
		    						revealedNodes.remove(nextProbNet.getProbNode(alwaysObservedVariable));
		    				}						
							AsymmetryGraphNode node = resolve(nextProbNet, originalProbNet, root);
							expectedUtility = node.getExpectedUtility();
							TablePotential evidenceProbability = node.getEvidenceProbability();
							for(ProbNode revealedNode : revealedNodes)
							{
								Variable revealedVariable = revealedNode.getVariable();
								List<TablePotential> potentials = new ArrayList<>();
								//TablePotential marginalProbability = getMarginalProbability(revealedVariable, originalProbNet, root, alwaysObservedVariables);
								List<Variable> potentialVariables = evidenceProbability.getVariables();
								int index = potentialVariables.indexOf(revealedVariable);
								if(index != -1)
								{
									potentialVariables.set(index, potentialVariables.get(0));
									potentialVariables.set(0, revealedVariable);
									TablePotential conditionalProbability = DiscretePotentialOperations.reorder(evidenceProbability, potentialVariables);
									DiscretePotentialOperations.normalize(conditionalProbability);
									potentials.add(conditionalProbability);
									potentials.add(expectedUtility);
		    						expectedUtility = DiscretePotentialOperations.multiplyAndMarginalize(potentials, revealedVariable);
		    						evidenceProbability = DiscretePotentialOperations.marginalize(evidenceProbability, revealedVariable);
								}
								
								// Eliminate unobserved variables from utility
								Set<Variable> variablesToEliminate = new HashSet<>(expectedUtility.getVariables());
								variablesToEliminate.removeAll(alwaysObservedVariables);
								while(!variablesToEliminate.isEmpty())
								{
									Variable variableToEliminate = variablesToEliminate.iterator().next();
									Potential potential = probNet.getProbNode(variableToEliminate).getPotentials().get(0);
									variablesToEliminate.addAll(potential.getVariables());
									variablesToEliminate.remove(variableToEliminate);
									List<TablePotential> projectedPotentials = potential.tableProject(new EvidenceCase(), null);
									TablePotential probability = DiscretePotentialOperations.multiplyAndMarginalize(projectedPotentials, variableToEliminate);
									projectedPotentials.add(expectedUtility);
									expectedUtility = DiscretePotentialOperations.multiplyAndMarginalize(projectedPotentials, variableToEliminate);
									expectedUtility = DiscretePotentialOperations.divide(expectedUtility, probability);
								}
							}
							for(int j = 0; j<evidenceProbability.values.length;++j)
								newEvidenceProbability.values[i+j*asymmetricObservedVariable.getNumStates()]=evidenceProbability.values[j];
							node.setExpectedUtility(expectedUtility);
							resolvedStates.add(node);
						}
						root.setEvidenceProbability(newEvidenceProbability);
						// Join all states into single utility potential 
						List<Variable> potentialVariables = resolvedStates.get(0).getExpectedUtility().getVariables();
						potentialVariables.add(asymmetricObservedVariable);
						expectedUtility = new TablePotential(potentialVariables, PotentialRole.UTILITY);
						for(int i=0; i<resolvedStates.size(); ++i)
						{
							TablePotential newExpectedUtility = resolvedStates.get(i).getExpectedUtility();
							for(int j=0; j<newExpectedUtility.values.length;++j)
								expectedUtility.values[i] = newExpectedUtility.values[j];
						}
						root.setExpectedUtility(expectedUtility);
		    		}else
		    		{
		    			List<ProbNode> nextDecisions = getNextDecisions(probNet);
		    			List<TablePotential> resolvedDecisions = new ArrayList<>();
		    			for(ProbNode nextDecision : nextDecisions)
		    			{
		        			List<AsymmetryGraphNode> resolvedStates = new ArrayList<>();
		        			Variable decisionVariable = nextDecision.getVariable();
	    					for(int i=0; i< decisionVariable.getNumStates() ; ++i)
							{
								State state = decisionVariable.getStates()[i];
			    				root = new AsymmetryGraphNode(decisionVariable, i);
			    				root.setParent(parentNode);
			    				List<Variable> remainingVariablesAfterBranching = getRemainingVariablesAfterBranching(probNet, nextDecision, state);
			    				Collections.sort(remainingVariablesAfterBranching);
			    				ProbNet decisionlessProbNet = null;
			    				List<ProbNode> revealedNodes = null;
			    				if(!networkCache.containsKey(remainingVariablesAfterBranching))
			    				{
			    					decisionlessProbNet = probNet.copy();
			    					ProbNode decisionNode =  decisionlessProbNet.getProbNode(decisionVariable);
			    					// Project potentials depending on decision to this particular state
			    					projectPotentials(decisionNode, state);
			    					// 	Reveal, apply restrictions and prune model
			    					revealedNodes = applyRestrictionsAndReveal(decisionlessProbNet, decisionNode, state);
			    					decisionlessProbNet.removeProbNode(decisionNode);
			    					networkCache.put(remainingVariablesAfterBranching, decisionlessProbNet);
			    				}else
			    				{
			    					decisionlessProbNet = networkCache.get(remainingVariablesAfterBranching);
			    					revealedNodes = ProbNetOperations.getAlwaysObservedVariables(decisionlessProbNet);
			    					for(Variable alwaysObservedVariable : alwaysObservedVariables)
			    						revealedNodes.remove(decisionlessProbNet.getProbNode(alwaysObservedVariable));
			    				}
		    					AsymmetryGraphNode node = resolve(decisionlessProbNet, originalProbNet, root);
		    					expectedUtility = node.getExpectedUtility();
								TablePotential evidenceJointProbability = node.getEvidenceProbability();
		    					for(ProbNode revealedNode : revealedNodes)
		    					{
		    						Variable revealedVariable = revealedNode.getVariable();
									List<TablePotential> potentials = new ArrayList<>();
									//TablePotential marginalProbability = getMarginalProbability(revealedVariable, originalProbNet, root, alwaysObservedVariables);
									List<Variable> potentialVariables = evidenceJointProbability.getVariables();
									int index = potentialVariables.indexOf(revealedVariable);
									if(index!=-1)
									{
										potentialVariables.set(index, potentialVariables.get(0));
										potentialVariables.set(0, revealedVariable);
										TablePotential conditionalProbability = DiscretePotentialOperations.reorder(evidenceJointProbability, potentialVariables);
										DiscretePotentialOperations.normalize(conditionalProbability);
										potentials.add(conditionalProbability);
										potentials.add(expectedUtility);
			    						expectedUtility = DiscretePotentialOperations.multiplyAndMarginalize(potentials, revealedVariable);
			    						evidenceJointProbability = DiscretePotentialOperations.marginalize(evidenceJointProbability, revealedVariable);
									}
		    						//expectedUtility = DiscretePotentialOperations.divide(expectedUtility, marginalProbability);
		    					}
								root.setEvidenceProbability(evidenceJointProbability);
		    					// Make sure always observed variables are in all potentials
	    						if(!expectedUtility.getVariables().containsAll(alwaysObservedVariables))
	    						{
	    							List<Variable> potentialVariables = expectedUtility.getVariables();
	    							for(Variable alwaysObservedVariable : alwaysObservedVariables)
	    								if(!potentialVariables.contains(alwaysObservedVariable))
	    									potentialVariables.add(alwaysObservedVariable);
	    							
	    							double[] originalValues = expectedUtility.values; 
	    							expectedUtility = new TablePotential(potentialVariables, expectedUtility.getPotentialRole());
	    							int ind=0;
	    							while(ind<expectedUtility.values.length)
	    							{
	    								for(int j=0; j<originalValues.length;++j)
	    									expectedUtility.values[ind++] = originalValues[j];
	    							}
	    						}	    					
		    					node.setExpectedUtility(expectedUtility);
		    					resolvedStates.add(node);    				
		    				}
	    					// Join by maximization
		    				expectedUtility = resolvedStates.get(0).getExpectedUtility();
		    				for(int i=1; i<resolvedStates.size(); ++i)
		    				{
		    					TablePotential newExpectedUtility = resolvedStates.get(i).getExpectedUtility();
		    					for(int j=0; j<expectedUtility.values.length;++j)
		    						expectedUtility.values[j] = newExpectedUtility.values[j] > expectedUtility.values[j]? newExpectedUtility.values[j] : expectedUtility.values[j];
		    				}
		    				resolvedDecisions.add(expectedUtility);
		    			}
		    			//  Join by maximization
						expectedUtility = resolvedDecisions.get(0);
						for(int i=1; i<resolvedDecisions.size(); ++i)
						{
							TablePotential newExpectedUtility = resolvedDecisions.get(i);
							for(int j=0; j<expectedUtility.values.length;++j)
								expectedUtility.values[j] = newExpectedUtility.values[j] > expectedUtility.values[j]? newExpectedUtility.values[j] : expectedUtility.values[j];
						}
						root.setExpectedUtility(expectedUtility);
		    		}
		    	}else
		    	{
		    		root = new AsymmetryGraphNode();
		    		root.setParent(parentNode);
		    		VariableElimination variableElimination = new VariableElimination(probNet);
		    		variableElimination.setConditioningVariables(alwaysObservedVariables);
		    		// TODO build the optimal strategy tree
		    		//Potential optimalStrategy = buildOptimalStrategyTree(variableElimination, probNet);
		    		root.setExpectedUtility(variableElimination.getGlobalUtility());
	    			root.setEvidenceProbability(getEvidenceProbability(originalProbNet, root, alwaysObservedVariables, scenario.getMap()));
		    	}
				utilityCache.put(scenario, root.getExpectedUtility());
				probabilityCache.put(scenario, root.getEvidenceProbability());
			}else
			{
				root = new AsymmetryGraphNode();
	    		root.setParent(parentNode);
				expectedUtility = utilityCache.get(scenario);
				root.setExpectedUtility(expectedUtility);
				if(probabilityCache.containsKey(scenario))
				{
					List<ProbNode> alwaysObservedNodes = ProbNetOperations.getAlwaysObservedVariables (probNet);
					List<Variable> alwaysObservedVariables = ProbNet.getVariables(alwaysObservedNodes);
	    			root.setEvidenceProbability(getEvidenceProbability(originalProbNet, root, alwaysObservedVariables, scenario.getMap()));
	    			probabilityCache.put(scenario, root.getEvidenceProbability());
				}
    			root.setEvidenceProbability(probabilityCache.get(scenario));
			}

    	}catch(Exception e)
    	{
    		e.printStackTrace();
    	}
    	//System.out.println(root.toString());
        return root;
    }
    
    private TablePotential getEvidenceProbability(ProbNet probNet, AsymmetryGraphNode node, List<Variable> alwaysObservedVariables, HashMap<Variable, Integer> scenarioMap) throws Exception
    {
    	List<Variable> potentialVariables = new ArrayList<>(alwaysObservedVariables);
    	TablePotential jointProbability = new TablePotential(potentialVariables, PotentialRole.CONDITIONAL_PROBABILITY);
 		int[] offsets = jointProbability.getOffsets();
 		int[] dimensions = jointProbability.getDimensions();
		List<Potential> parentPotentials = getScenarioPotentials(probNet, node.getParent());
		for(Variable alwaysObservedVariable : alwaysObservedVariables)
		{
			parentPotentials.addAll(probNet.getProbNode(alwaysObservedVariable).getPotentials());
		}
		Set<Variable> unobservedVariables = new HashSet<>();
		for(Potential potential : parentPotentials)
		{
			unobservedVariables.addAll(potential.getVariables());
		}
		unobservedVariables.removeAll(alwaysObservedVariables);
		unobservedVariables.removeAll(scenarioMap.keySet());
		if(unobservedVariables.isEmpty())
		{
			for(int i=0; i<jointProbability.values.length; ++i)
			{
				for(int j=0;j<potentialVariables.size();++j)
					scenarioMap.put(potentialVariables.get(j), (i/offsets[j]) % dimensions[j]);
				double probability = 1;
				for(Potential potential : parentPotentials)
				{
					probability *= potential.getProbability(scenarioMap);
				}
				jointProbability.values[i] = probability;
			}
		}else
		{
			List<Variable> unobservedVariableList = new ArrayList<>(unobservedVariables);
			for(Variable unobservedVariable : unobservedVariableList)
			{
				parentPotentials.addAll(probNet.getProbNode(unobservedVariable).getPotentials());
			}
			int[] unobservedDimensions = TablePotential.calculateDimensions(unobservedVariableList);
			int[] unobservedOffsets = TablePotential.calculateOffsets(unobservedDimensions);
			int numConfigurations = TablePotential.computeTableSize(unobservedVariableList);
			for(int i=0; i<jointProbability.values.length; ++i)
			{
				for(int j=0;j<potentialVariables.size();++j)
					scenarioMap.put(potentialVariables.get(j), (i/offsets[j]) % dimensions[j]);
				double totalProbability = 0;
				for(int k=0; k<numConfigurations; ++k)
				{
					for(int j=0;j<unobservedVariableList.size();++j)
						scenarioMap.put(unobservedVariableList.get(j), (k/unobservedOffsets[j]) % unobservedDimensions[j]);
					double probability = 1;
					for(Potential potential : parentPotentials)
					{

						probability *= potential.getProbability(scenarioMap);
					}
					totalProbability += probability;
				}
				jointProbability.values[i] = totalProbability;
			}
		}
		return jointProbability;
    }

	private HashMap<Variable,Integer> getScenarioMap(ProbNet probNet, AsymmetryGraphNode parentNode)
			throws InvalidStateException, IncompatibleEvidenceException {
		HashMap<Variable,Integer> scenarioMap = new LinkedHashMap<>();
		AsymmetryGraphNode node = parentNode;
		while(node != null)
		{
			scenarioMap.put(node.getAsymmetricVariable(), node.getState());
			node = node.getParent();
		}
		return scenarioMap;
	}

	private List<Potential> getScenarioPotentials(ProbNet probNet, AsymmetryGraphNode node) {
		List<Potential> parentPotentials = new ArrayList<>(); 
		AsymmetryGraphNode currentNode = node;
		while(currentNode != null)
		{
			ProbNode probNode = probNet.getProbNode(currentNode.getAsymmetricVariable());
			if(probNode == null)
			{
				try {
					probNode = probNet.getProbNode(currentNode.getAsymmetricVariable().getName());
				} catch (ProbNodeNotFoundException e) {
				}
			}
			List<Potential> potentials = probNode.getPotentials();
			if(potentials !=null && !potentials.isEmpty())
				parentPotentials.add(potentials.get(0));
			currentNode = currentNode.getParent();
		}
		return parentPotentials;
	}

	private static void projectPotentials(ProbNode decisionNode, State state)
			throws InvalidStateException, IncompatibleEvidenceException,
			NonProjectablePotentialException, WrongCriterionException {
		
    	EvidenceCase decisionEvidence = new EvidenceCase();
    	ProbNet probNet = decisionNode.getProbNet();
		decisionEvidence.addFinding(new Finding(decisionNode.getVariable(), state));
		for(Potential potential : probNet.getPotentials(decisionNode.getVariable()))
		{
			List<TablePotential> projectedPotentials = potential.tableProject(decisionEvidence, null);
			probNet.getProbNode(potential.getConditionedVariable()).setPotential(projectedPotentials.get(0));
		}    	
    }

	private static List<ProbNode> getNextDecisions(ProbNet probNet) {
		
		List<ProbNode> decisionNodes = ProbNetOperations.getParentlessDecisions(probNet);
		// Check if the nodes revealed by a decision node are the subset of another
		// In that case we don't need to consider them as valid orders
		List<List<ProbNode>> revealedNodes = new ArrayList<>();
		for (ProbNode node : decisionNodes) {
			List<ProbNode> revealedByDecision = new ArrayList<>();
			for (Link link : node.getNode().getLinks()) {
				if (link.getNode1().getObject().equals(node) && link.hasRevealingConditions()) {
					revealedByDecision.add((ProbNode) link.getNode2().getObject());
				}
			}
			revealedNodes.add(revealedByDecision);
		}
		List<ProbNode> dominatedDecisions = new ArrayList<>();
		for (int i=0; i<decisionNodes.size(); ++i) {
			ProbNode nodeA = decisionNodes.get(i);
			for (int j=0; j<decisionNodes.size(); ++j) {
				ProbNode nodeB = decisionNodes.get(j);
				if (nodeA != nodeB
						&& revealedNodes.get(i).containsAll(revealedNodes.get(j)))
					dominatedDecisions.add(nodeB);
			}
		}
		decisionNodes.removeAll(dominatedDecisions);

		return decisionNodes;
	}

	private static List<ProbNode> getAsymmetricObservableNodes(List<ProbNode> alwaysObservedNodes) {
		
		List<ProbNode> asymmetricObservableNodes = new ArrayList<>();
		
		for(ProbNode alwaysObservedNode : alwaysObservedNodes)
		{
			boolean hasAsymmetry = false;
			for (Link link : alwaysObservedNode.getNode().getLinks()) {
				hasAsymmetry |= link.getNode1().getObject().equals(alwaysObservedNode) && link.hasRestrictions();
			}
			if(hasAsymmetry)
				asymmetricObservableNodes.add(alwaysObservedNode);
		}
		
		return asymmetricObservableNodes;
	}

	private static Potential buildOptimalStrategyTree(VariableElimination variableElimination,
			ProbNet probNet) throws IncompatibleEvidenceException, UnexpectedInferenceException {
		// TODO Auto-generated method stub
		List<ProbNode> decisionSequence = ProbNetOperations.getDecisionSequence(probNet);
		return variableElimination.getGlobalUtility();
	}

	private static List<Variable> getRemainingVariablesAfterBranching(ProbNet probNet, ProbNode probNode, State state)
			throws Exception    
	{
		List<Variable> remainingVariables = probNet.getVariables();
		for (Link link : probNode.getNode ().getLinks ())
        {
            if(link.getNode1 ().getObject ().equals (probNode)) // Our node is the source node
            {
            	// Reveal nodes
                if(link.hasRestrictions ())
                {
                    ProbNode destinationNode = (ProbNode) link.getNode2 ().getObject ();
                	//Apply restrictions
                    List<State> nonRestrictedStates = ProbNetOperations.getUnrestrictedStates(link, state);
                
                    if(nonRestrictedStates.isEmpty ())
                    {
                        // Remove destination node and its descendants!
                        Stack<ProbNode> disposableNodes = new Stack<> ();
                        disposableNodes.push (destinationNode);
                        while(!disposableNodes.isEmpty ())
                        {
                            ProbNode disposableNode = disposableNodes.pop ();
                            // If it's a decision node, check if there is another 
                            // path to it from another decision
                            if(disposableNode.getNodeType() != NodeType.DECISION ||
                                    disposableNode == destinationNode || 
                                    !ProbNetOperations.hasAnotherPredecessorDecision(disposableNode, destinationNode, probNet))
                            {
                                for(Node descendant : disposableNode.getNode ().getChildren ())
                                {
                                    disposableNodes.push((ProbNode)descendant.getObject ());
                                }
                                remainingVariables.remove (disposableNode.getVariable());
                            }
                        }
                        
                    }else if(nonRestrictedStates.size () == 1) 
                    {
                    	// Remove variables with a single state
                    	State remainingState = nonRestrictedStates.get (0);
                    	List<Variable> remainingAfterRestriction = getRemainingVariablesAfterBranching(probNet, destinationNode, remainingState);
                        remainingVariables.remove (destinationNode.getVariable());
                        remainingVariables.retainAll(remainingAfterRestriction);
                    }else if(nonRestrictedStates.size () < destinationNode.getVariable ().getStates ().length)
                    {
                        // At least one of the states of the destination node is restricted.
                    	Variable originalVariable = destinationNode.getVariable ();
                        State[] unrestrictedStates = nonRestrictedStates.toArray (new State[0]);
                        Variable restrictedVariable = new Variable (originalVariable.getName (), unrestrictedStates);
                        restrictedVariable.setVariableType (destinationNode.getVariable ().getVariableType ());
                        remainingVariables.remove (originalVariable);
                        remainingVariables.add(restrictedVariable);
                    }
                }
            }
         }
		remainingVariables.remove(probNode.getVariable());
		return remainingVariables;
	}

	private static List<ProbNode> applyRestrictionsAndReveal(ProbNet probNet, ProbNode probNode, State state)
			throws Exception    {

    	List<ProbNode> revealedVariables = new ArrayList<>();
		
		for (Link link : probNode.getNode ().getLinks ())
        {
            if(link.getNode1 ().getObject ().equals (probNode)) // Our node is the source node
            {
            	// Reveal nodes
                ProbNode destinationNode = (ProbNode) link.getNode2 ().getObject ();
                if(destinationNode.getNodeType () == NodeType.CHANCE)
                {
                    if (link.hasRevealingConditions ())
                    {
                        if (link.getRevealingStates ().contains (state))
                        {
                            destinationNode.setAlwaysObserved (true);
                            revealedVariables.add(destinationNode);
                        }
                    }
                }
                if(link.hasRestrictions ())
                {
                	//Apply restrictions
                    List<State> nonRestrictedStates = ProbNetOperations.getUnrestrictedStates(link, state);
                
                    if(nonRestrictedStates.isEmpty ())
                    {
                        // Remove destination node and its descendants!
                        Stack<ProbNode> disposableNodes = new Stack<> ();
                        disposableNodes.push (destinationNode);
                        while(!disposableNodes.isEmpty ())
                        {
                            ProbNode disposableNode = disposableNodes.pop ();
                            // If it's a decision node, check if there is another 
                            // path to it from another decision
                            if(disposableNode.getNodeType() != NodeType.DECISION ||
                                    disposableNode == destinationNode || 
                                    !ProbNetOperations.hasAnotherPredecessorDecision(disposableNode, destinationNode, probNet))
                            {
                                for(Node descendant : disposableNode.getNode ().getChildren ())
                                {
                                    disposableNodes.push((ProbNode)descendant.getObject ());
                                }
                                probNet.removeProbNode (disposableNode);
                            }
                        }
                        
                    }else if(nonRestrictedStates.size () == 1) 
                    {
                    	// Remove variables with a single state
                    	State remainingState = nonRestrictedStates.get (0);
                    	projectPotentials(destinationNode, remainingState);
                        applyRestrictionsAndReveal(probNet, destinationNode, remainingState);
                        probNet.removeProbNode (destinationNode);
                    }else if(nonRestrictedStates.size () < destinationNode.getVariable ().getStates ().length)
                    {
                        // At least one of the states of the destination node is restricted.
                        // Make a copy of the variable and remove the restricted states
                    	Variable originalVariable = destinationNode.getVariable ();
                        State[] unrestrictedStates = nonRestrictedStates.toArray (new State[0]);
                        Variable restrictedVariable = new Variable (originalVariable.getName (), unrestrictedStates);
                        // Adapt potentials
                        adaptPotentials(originalVariable, restrictedVariable, probNet);
                        restrictedVariable.setVariableType (destinationNode.getVariable ().getVariableType ());
                        destinationNode.setVariable(restrictedVariable);
                    }
                }
            }
         } 
		return revealedVariables;
    }

	private static void adaptPotentials(Variable originalVariable, Variable restrictedVariable, ProbNet probNet) throws Exception {
		List<Potential> potentials = probNet.getPotentials(originalVariable);
		boolean[] isRestricted = new boolean[originalVariable.getStates().length];
		State[] originalStates = originalVariable.getStates();
		State[] restrictedStates = restrictedVariable.getStates();
		for(int i=0; i<originalStates.length; ++i)
		{
			isRestricted[i] = true;
			for(int j=0; j<restrictedStates.length; ++j)
				isRestricted[i] &= originalStates[i] != restrictedStates[j];
		}
		
		for(Potential potential : potentials)
		{
			Potential newPotential = null;
			if(potential instanceof TablePotential)
			{
				TablePotential originalTablePotential = (TablePotential) potential;
				List<Variable> variables = originalTablePotential.getVariables();
				int[] offsets = originalTablePotential.getOffsets();
				int index = variables.indexOf(originalVariable);
				variables.remove(index);
				variables.add(restrictedVariable);
				TablePotential restrictedTablePotential = new TablePotential(variables, originalTablePotential.getPotentialRole()); 
				int i = 0;
				for(int j=0; j <originalTablePotential.values.length; ++j)
				{
					if(!isRestricted[(j / offsets[index]) % originalStates.length])
						restrictedTablePotential.values[i++] = originalTablePotential.values[j]; 
				}
				newPotential = restrictedTablePotential;
			}else {
				// TODO implement it for other types of potentials
				throw new Exception("Filtering of potentials of unrestricted states is not implemented for this type of potential");
			}
			probNet.getProbNode(potential.getConditionedVariable()).setPotential(newPotential);
		}
		
	}    	
	
}

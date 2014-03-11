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
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Stack;

import org.openmarkov.core.exception.IncompatibleEvidenceException;
import org.openmarkov.core.exception.InvalidStateException;
import org.openmarkov.core.exception.NonProjectablePotentialException;
import org.openmarkov.core.exception.NotEvaluableNetworkException;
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

	private Map<Variable, Potential> strategy = null;
	private boolean isResolved = false;
	private TablePotential globalUtility = null;
	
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
		AsymmetryGraphNode root = resolve (probNet, probNet, null);
		globalUtility = root.getExpectedUtility();
		List<Potential> conditionedPotentials = root.getConditionedPotentials();
		for(Variable variable : globalUtility.getVariables())
		{
			List<Potential> newPotentials = new ArrayList<>();
			List<TablePotential> potentials = new ArrayList<>();
			for(Potential conditionedPotential : conditionedPotentials)
			{
				if(conditionedPotential.contains(variable))
				{
					potentials.add((TablePotential)conditionedPotential);
				}else
				{
					newPotentials.add(conditionedPotential);
				}
			}
			TablePotential probability = DiscretePotentialOperations.multiplyAndMarginalize(potentials, variable);
			newPotentials.add(probability);
			conditionedPotentials = newPotentials;
			potentials.add(globalUtility);
			globalUtility = DiscretePotentialOperations.multiplyAndMarginalize(potentials, variable);
			globalUtility = DiscretePotentialOperations.divide(globalUtility, probability);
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
					for(State state : asymmetricObservedVariable.getStates())
					{
						root = new AsymmetryGraphNode(asymmetricObservedVariable, state);
						root.setParent(parentNode);
						ProbNet nextProbNet = probNet.copy();
	    				ProbNode asymmetricObservedNode =  nextProbNet.getProbNode(asymmetricObservedVariable);
						// Project potentials depending on decision to this particular state
	    				projectPotentials(asymmetricObservedNode, state);
						// Reveal, apply restrictions and prune model
	    				List<ProbNode> revealedNodes = applyRestrictionsAndReveal(nextProbNet, asymmetricObservedNode, state);
	    				nextProbNet.removeProbNode(asymmetricObservedNode);
						AsymmetryGraphNode node = resolve(nextProbNet, originalProbNet, root);
						TablePotential expectedUtility = node.getExpectedUtility();
						for(ProbNode revealedNode : revealedNodes)
						{
							Variable revealedVariable = revealedNode.getVariable();
							List<Potential> newPotentials = new ArrayList<>();
							List<TablePotential> potentials = new ArrayList<>();
							for(Potential conditionedPotential : node.getConditionedPotentials())
							{
								if(conditionedPotential.contains(revealedVariable))
								{
									potentials.add((TablePotential)conditionedPotential);
								}else
								{
									newPotentials.add(conditionedPotential);
								}
							}
							TablePotential probability = DiscretePotentialOperations.multiplyAndMarginalize(potentials, revealedVariable);
							newPotentials.add(probability);
							node.setConditionedPotentials(newPotentials);
							potentials.add(expectedUtility);
							expectedUtility = DiscretePotentialOperations.multiplyAndMarginalize(potentials, revealedVariable);
							expectedUtility = DiscretePotentialOperations.divide(expectedUtility, probability);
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
								probability = DiscretePotentialOperations.multiplyAndMarginalize(projectedPotentials, variableToEliminate);
								projectedPotentials.add(expectedUtility);
								expectedUtility = DiscretePotentialOperations.multiplyAndMarginalize(projectedPotentials, variableToEliminate);
								expectedUtility = DiscretePotentialOperations.divide(expectedUtility, probability);
							}
						}					
						node.setExpectedUtility(expectedUtility);
						resolvedStates.add(node);
						root.setConditionedPotentials(node.getConditionedPotentials());
					}
					// Join all states into single utility potential 
					List<Variable> potentialVariables = resolvedStates.get(0).getExpectedUtility().getVariables();
					potentialVariables.add(asymmetricObservedVariable);
					TablePotential expectedUtility = new TablePotential(potentialVariables, PotentialRole.UTILITY);
					int index = 0;
					for(int i=0; i<resolvedStates.size(); ++i)
					{
						TablePotential newExpectedUtility = resolvedStates.get(i).getExpectedUtility();
						for(int j=0; j<newExpectedUtility.values.length;++j)
							expectedUtility.values[index++] = newExpectedUtility.values[j];
					}
					root.setExpectedUtility(expectedUtility);
					// create marginalised probability potential for observed variable
					TablePotential marginalisedProbability = new TablePotential(Arrays.asList(asymmetricObservedVariable), PotentialRole.CONDITIONAL_PROBABILITY);
					List<Potential> parentPotentials = getParentPotentials(originalProbNet, root);
					EvidenceCase evidenceCase = getParentEvidence(originalProbNet, parentNode);
					evidenceCase.addFinding(new Finding(asymmetricObservedVariable, 0));
					for(int i=0; i<asymmetricObservedVariable.getNumStates(); ++i)
					{
						evidenceCase.changeFinding(new Finding(asymmetricObservedVariable, i));
						marginalisedProbability.values[i] = getProbability(parentPotentials, originalProbNet, evidenceCase);
					}
					marginalisedProbability = DiscretePotentialOperations.normalize(marginalisedProbability);
					root.getConditionedPotentials().add(marginalisedProbability);
	    		}else
	    		{
	    			List<ProbNode> nextDecisions = getNextDecisions(probNet);
	    			List<TablePotential> resolvedDecisions = new ArrayList<>();
	    			for(ProbNode nextDecision : nextDecisions)
	    			{
	        			List<AsymmetryGraphNode> resolvedStates = new ArrayList<>();
	        			Variable decisionVariable = nextDecision.getVariable();
	    				for(State state : decisionVariable.getStates())
	    				{
		    				root = new AsymmetryGraphNode(decisionVariable, state);
		    				root.setParent(parentNode);
	    					ProbNet decisionlessProbNet = probNet.copy();
	        				ProbNode decisionNode =  decisionlessProbNet.getProbNode(decisionVariable);
	    					// Project potentials depending on decision to this particular state
	        				projectPotentials(decisionNode, state);
	    					// Reveal, apply restrictions and prune model
	        				List<ProbNode> revealedNodes = applyRestrictionsAndReveal(decisionlessProbNet, decisionNode, state);
	    					decisionlessProbNet.removeProbNode(decisionNode);
	    					AsymmetryGraphNode node = resolve(decisionlessProbNet, originalProbNet, root);
	    					TablePotential expectedUtility = node.getExpectedUtility();
	    					for(ProbNode revealedNode : revealedNodes)
	    					{
	    						Variable revealedVariable = revealedNode.getVariable();
	    						List<Potential> newPotentials = new ArrayList<>();
	    						List<TablePotential> potentials = new ArrayList<>();
	    						for(Potential conditionedPotential : node.getConditionedPotentials())
	    						{
	    							if(conditionedPotential.contains(revealedVariable))
	    							{
	    								potentials.add((TablePotential)conditionedPotential);
	    							}else
	    							{
	    								newPotentials.add(conditionedPotential);
	    							}
	    						}
	    						if(!potentials.isEmpty())
	    						{
		    						TablePotential probability = DiscretePotentialOperations.multiplyAndMarginalize(potentials, revealedVariable);
		    						newPotentials.add(probability);
		    						node.setConditionedPotentials(newPotentials);
		    						potentials.add(expectedUtility);
		    						expectedUtility = DiscretePotentialOperations.multiplyAndMarginalize(potentials, revealedVariable);
		    						expectedUtility = DiscretePotentialOperations.divide(expectedUtility, probability);
	    						}
	    					}
	    					// Make sure always observed variables are in all potentials
    						if(!expectedUtility.getVariables().containsAll(alwaysObservedVariables))
    						{
    							List<Variable> variables = expectedUtility.getVariables();
    							for(Variable alwaysObservedVariable : alwaysObservedVariables)
    								if(!variables.contains(alwaysObservedVariable))
    									variables.add(alwaysObservedVariable);
    							
    							double[] originalValues = expectedUtility.values; 
    							expectedUtility = new TablePotential(variables, expectedUtility.getPotentialRole());
    							int i=0;
    							while(i<expectedUtility.values.length)
    							{
    								for(int j=0; j<originalValues.length;++j)
    									expectedUtility.values[i++] = originalValues[j];
    							}
    						}	    					
	    					node.setExpectedUtility(expectedUtility);
	    					root.setConditionedPotentials(node.getConditionedPotentials());
	    					resolvedStates.add(node);    				
	    				}
	    				// Join by maximization
	    				TablePotential expectedUtility = resolvedStates.get(0).getExpectedUtility();
	    				for(int i=1; i<resolvedStates.size(); ++i)
	    				{
	    					TablePotential newExpectedUtility = resolvedStates.get(i).getExpectedUtility();
	    					for(int j=0; j<expectedUtility.values.length;++j)
	    						expectedUtility.values[j] = newExpectedUtility.values[j] > expectedUtility.values[j]? newExpectedUtility.values[j] : expectedUtility.values[j];
	    				}
	    				resolvedDecisions.add(expectedUtility);
	    			}
	    			//  Join by maximization
					TablePotential expectedUtility = resolvedDecisions.get(0);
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
	    		List<Potential> probabilityPotentials = new ArrayList<>();
	    		for(Potential potential : variableElimination.getConditionedPotentials())
	    		{
	    			if(!potential.isUtility())
	    				probabilityPotentials.add(potential);
	    		}
	    		root.setConditionedPotentials(probabilityPotentials);
	    	}
    	}catch(Exception e)
    	{
    		e.printStackTrace();
    	}
    	
        return root;
    }
    
	private double getProbability(List<Potential> parentPotentials, ProbNet originalProbNet, EvidenceCase evidenceCase) throws InvalidStateException, IncompatibleEvidenceException {
		Set<Variable> variableSet = new HashSet<>();
		double probability = 0;
		for(Potential potential : parentPotentials)
		{
			variableSet.addAll(potential.getVariables());
		}
		if(evidenceCase.getVariables().containsAll(variableSet))
		{
			probability = 1;
			for(Potential potential : parentPotentials)
			{
				probability *= potential.getProbability(evidenceCase);
			}
		}else
		{
			evidenceCase = new EvidenceCase(evidenceCase);
			variableSet.removeAll(evidenceCase.getVariables());
			Variable variable =  variableSet.iterator().next();
			parentPotentials = new ArrayList<>(parentPotentials);
			List<Potential> potentials = probNet.getProbNode(variable).getPotentials();
			if(potentials !=null && !potentials.isEmpty())
				parentPotentials.add(potentials.get(0));
			evidenceCase.addFinding(new Finding(variable, 0));
			for(int i= 0; i < variable.getNumStates() ; i++)
			{
				evidenceCase.changeFinding(new Finding(variable, i));
				probability += getProbability(parentPotentials, originalProbNet, evidenceCase);
			}
		}
		return probability;
	}

	private EvidenceCase getParentEvidence(ProbNet probNet, AsymmetryGraphNode parentNode)
			throws InvalidStateException, IncompatibleEvidenceException {
		EvidenceCase evidence = new EvidenceCase();
		AsymmetryGraphNode node = parentNode;
		while(node != null)
		{
			evidence.addFinding(new Finding(node.getAsymmetricVariable(), node.getState()));
			node = node.getParent();
		}
		return evidence;
	}

	private List<Potential> getParentPotentials(ProbNet probNet, AsymmetryGraphNode parentNode) {
		List<Potential> parentPotentials = new ArrayList<>(); 
		AsymmetryGraphNode node = parentNode;
		while(node != null)
		{
			List<Potential> potentials = probNet.getProbNode(node.getAsymmetricVariable()).getPotentials();
			if(potentials !=null && !potentials.isEmpty())
				parentPotentials.add(potentials.get(0));
			node = node.getParent();
		}
		return parentPotentials;
	}

	private static void projectPotentials(ProbNode decisionNode, State state)
			throws InvalidStateException, IncompatibleEvidenceException,
			NonProjectablePotentialException, WrongCriterionException {
		
    	EvidenceCase decisionEvidence = new EvidenceCase();
//		decisionEvidence.addFinding(new Finding(decisionNode.getVariable(), state));
//		for(Node child : decisionNode.getNode().getChildren())
//		{
//			ProbNode childNode = (ProbNode)child.getObject();
//			if(childNode.getNodeType()!= NodeType.DECISION)
//			{
//				List<TablePotential> projectedPotentials = childNode.getPotentials().get(0).tableProject(decisionEvidence, null);
//				childNode.setPotential(projectedPotentials.get(0));
//			}
//		}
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
		Map<ProbNode, Set<ProbNode>> revealedNodes = new HashMap<>();
		for (ProbNode node : decisionNodes) {
			revealedNodes.put(node, new HashSet<ProbNode>());
			for (Link link : node.getNode().getLinks()) {
				if (link.getNode1().getObject().equals(node) && link.hasRevealingConditions()) {
					revealedNodes.get(node).add((ProbNode) link.getNode2().getObject());
				}
			}
		}
		List<ProbNode> dominatedDecisions = new ArrayList<>();
		for (ProbNode nodeA : decisionNodes) {
			for (ProbNode nodeB : decisionNodes) {
				if (nodeA != nodeB
						&& revealedNodes.get(nodeA).containsAll(revealedNodes.get(nodeB)))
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
                        // TODO adapt potentials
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

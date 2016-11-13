package org.openmarkov.inference.decompositionIntoSymmetricDANs;

import org.openmarkov.core.exception.NodeNotFoundException;
import org.openmarkov.core.model.graph.Link;
import org.openmarkov.core.model.network.*;

import java.util.List;
import java.util.Stack;

public class DANOperations {

    public static ProbNet instantiate(ProbNet originalDAN, Variable variable, State state) {
        ProbNet instantiatedNet = originalDAN.copy ();
        Node originalNode = null;
        try {
            originalNode = originalDAN.getNode(variable.getName());
        } catch (NodeNotFoundException e) {
            e.printStackTrace();
        }

        for (Link<Node> link : originalDAN.getLinks (originalNode))
        {
            if(link.getNode1 ().equals (originalNode)) // Our originalNode is the source originalNode
            {
                Node destinationNode = instantiatedNet.getNode (link.getNode2 ().getVariable ());
                // Remove link between restricting originalNode and restricted originalNode
                instantiatedNet.removeLink(link.getNode1().getVariable(), link.getNode2().getVariable(),true);
                if(destinationNode.getNodeType () == NodeType.CHANCE)
                {
                    if (link.hasRevealingConditions ())
                    {
                        if (link.getRevealingStates ().contains (state))
                        {
                            List<Node> predecessorDecisions = ProbNetOperations.getPredecessorDecisions(destinationNode, instantiatedNet);
                            // If it has predecessor decisions, do not reveal it yet, but add revealing links
                            // from every predecessor decision to the originalNode
                            if(predecessorDecisions.isEmpty())
                            {
                                destinationNode.setAlwaysObserved (true);
                            }else
                            {
                                for(Node predecessorDecision : predecessorDecisions)
                                {
                                    Link<Node> revealingArc = instantiatedNet.addLink(predecessorDecision, destinationNode, true);
                                    State[] predecessorDecisionStates = predecessorDecision.getVariable().getStates();
                                    for(int i=0; i<predecessorDecisionStates.length;++i)
                                        revealingArc.addRevealingState(predecessorDecisionStates[i]);
                                }
                            }
                        }
                    }
                }
                if(link.hasRestrictions ())
                {
                    State[] restrictedVariableStates = destinationNode.getVariable ().getStates ();
                    List<State> nonRestrictedStates = ProbNetOperations.getUnrestrictedStates(link, restrictedVariableStates, state);

                    if(nonRestrictedStates.isEmpty ())
                    {
                        // Remove destination originalNode and its descendants!
                        Stack<Node> disposableNodes = new Stack<> ();
                        disposableNodes.push (destinationNode);
                        while(!disposableNodes.isEmpty ())
                        {
                            Node disposableNode = disposableNodes.pop ();
                            // If it's a decision originalNode, check if there is another
                            // path to it from another decision
                            if(disposableNode.getNodeType() != NodeType.DECISION ||
                                    !ProbNetOperations.hasPredecessorDecision(disposableNode, instantiatedNet))
                            {
                                for(Node descendant : instantiatedNet.getChildren(disposableNode))
                                {
                                    disposableNodes.push(descendant);
                                }
                                instantiatedNet.removeNode (disposableNode);
                            }
                        }

//                    }else if(nonRestrictedStates.size () == 1) // Remove variables with a single variable
//                    {
//                        ProbNet probNetWithoutSingleStateVariable = probNetCopy.copy ();
//                        probNetWithoutSingleStateVariable.removeNode (probNetWithoutSingleStateVariable.getNode (destinationNode.getVariable ()));
//                        probNetCopy = applyRestrictionsAndReveal(probNetWithoutSingleStateVariable, destinationNode, nonRestrictedStates.get (0), originalProbNet);
                    }else if(nonRestrictedStates.size () < restrictedVariableStates.length)
                    {
                        // At least one of the states of the destination originalNode is restricted.
                        // Make a copy of the variable and remove the restricted states
                        State[] unrestrictedStates = nonRestrictedStates.toArray (new State[0]);
                        Variable restrictedVariable = new Variable (destinationNode.getVariable ().getName (), unrestrictedStates);
                        restrictedVariable.setVariableType (destinationNode.getVariable ().getVariableType ());
                        destinationNode.setVariable(restrictedVariable);
                    }else
                    {
                        // No state restricted, leave destinationNode as it is
                    }
                }
            }
        }

        instantiatedNet.removeNode (instantiatedNet.getNode (originalNode.getVariable ()));
        return instantiatedNet;
    }

    public static ProbNet prioritize(ProbNet dan, Variable decisionVariable) {
        return null;
    }
}
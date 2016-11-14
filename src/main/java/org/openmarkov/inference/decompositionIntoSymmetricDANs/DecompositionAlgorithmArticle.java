package org.openmarkov.inference.decompositionIntoSymmetricDANs;


import org.openmarkov.core.model.network.*;

import java.util.List;

public class DecompositionAlgorithmArticle {

    public void evaluateDSD(ProbNet dan, List<Variable> conditioningVariables, EvidenceCase evidenceCase) {
        List<Variable> alwaysObservedVariables = DANOperations.getAlwaysObservedVariables(dan);
        // TODO - Check DANOperations.getAsymmetricObservableVariables
        List<Variable> asymmetricObservedVariables = DANOperations.getAsymmetricObservableVariables(dan);
        if (DANOperations.isSymmetric(dan)) {
            // TODO - conditionalSymmetricEvaluation

        } else if(!asymmetricObservedVariables.isEmpty()) { //If O_A is not empty /

        } else if(DANOperations.getNextDecisions(dan).size() == 1) { // If exactly one decision D can be made first
            Variable decisionVariable = DANOperations.getNextDecisions(dan).get(0).getVariable();
            for (State state : decisionVariable.getStates()) {
                ProbNet dan_d = DANOperations.instantiate(dan, decisionVariable, state);

                // TODO - Recursive call
            }
        } else {
            // Get the decisions that can be made first
            List<Node> candidateDecisions = DANOperations.getNextDecisions(dan);

            // Prioritize each decision
            for (Node decision : candidateDecisions) {
                ProbNet prioritizedDAN = DANOperations.prioritize(dan, decision.getVariable());

                // TODO - Recursive call
            }
        }
    }
}

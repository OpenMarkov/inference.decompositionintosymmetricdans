package org.openmarkov.inference.decompositionIntoSymmetricDANs.core;

import java.text.DecimalFormat;

import org.openmarkov.core.dt.DecisionTreeBranch;
import org.openmarkov.core.dt.DecisionTreeElement;
import org.openmarkov.core.dt.DecisionTreeNode;
import org.openmarkov.core.model.network.Node;
import org.openmarkov.core.model.network.NodeType;
import org.openmarkov.core.model.network.ProbNet;
import org.openmarkov.core.model.network.Variable;
import org.openmarkov.core.model.network.potential.TablePotential;

public class EvaluationDecisionTreeNode extends DecisionTreeNode<Double> {
	
	//protected double utility = Double.NEGATIVE_INFINITY;
	
	public EvaluationDecisionTreeNode(Node node) {
		super(node);
		// TODO Auto-generated constructor stub
	}

	
	public EvaluationDecisionTreeNode(Node node, ProbNet dan) {
		super(node,dan);
	}




	public EvaluationDecisionTreeNode(Variable variable, ProbNet dan) {
		super(variable,dan);
	}


	@Override
	public boolean isBestDecision(DecisionTreeBranch branch) {
		boolean isBestDecision = false;
		if (nodeType == NodeType.DECISION) {
			isBestDecision = true;
			double thisUtility = (double) branch.getValuation();
			for (DecisionTreeElement otherBranch : children) {
				isBestDecision &= thisUtility >= (double)((DecisionTreeBranch) otherBranch).getValuation();
			}
		}
		return isBestDecision;
	}


	@Override
	public void setOnlyValueForValuation(TablePotential tablePotential) {
		this.setValuation(DANOperations.getOnlyValuePotential(tablePotential));
	}


	@Override
	public String formatValuation(DecimalFormat df, boolean addSlashPrefixIfItAddsContent) {
		double utility = getValuation();
		if (Double.isNaN(utility)) {
			utility = 0.0;
		}		
		String auxStr = "";
		if (addSlashPrefixIfItAddsContent) {
			auxStr += " / ";
		}		
		auxStr += " U=" + df.format(utility);
		return auxStr;
	}


}

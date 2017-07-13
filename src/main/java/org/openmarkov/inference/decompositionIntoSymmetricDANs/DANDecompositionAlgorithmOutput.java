package org.openmarkov.inference.decompositionIntoSymmetricDANs;

import java.util.List;

import org.openmarkov.core.model.network.potential.TablePotential;

public class DANDecompositionAlgorithmOutput {
	
		List<TablePotential> probability;
		public void setProbability(List<TablePotential> probability) {
			this.probability = probability;
		}
		public void setUtility(List<TablePotential> utility) {
			this.utility = utility;
		}
		public List<TablePotential> getProbability() {
			return probability;
		}
		public List<TablePotential> getUtility() {
			return utility;
		}
		List<TablePotential> utility;		


}

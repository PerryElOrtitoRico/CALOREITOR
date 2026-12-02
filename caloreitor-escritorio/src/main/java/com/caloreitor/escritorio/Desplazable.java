package com.caloreitor.escritorio;

/** JScrollPane con la rueda más rápida: los paneles comunes avanzan 1 px por paso si no se ajusta. */
public final class Desplazable {
	private Desplazable() {
	}

	public static javax.swing.JScrollPane de(java.awt.Component vista) {
		javax.swing.JScrollPane s = new javax.swing.JScrollPane(vista);
		s.getVerticalScrollBar().setUnitIncrement(32);
		s.getHorizontalScrollBar().setUnitIncrement(32);
		return s;
	}
}

package com.caloreitor.escritorio.comidas;

import com.caloreitor.app.logica.Parseo;
import com.caloreitor.app.logica.Textos;
import com.caloreitor.app.modelo.Consumo;
import com.caloreitor.app.modelo.Item;
import com.caloreitor.app.modelo.Macros;
import com.francos.ui.Paleta;
import com.francos.ui.TemaFrancOS;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;
import java.util.function.Consumer;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

/** Tarjeta de una comida al estilo MyFitnessPal (la usan Comidas y Planificador): cabecera, renglones tocables y pie con acciones. */
public final class Tarjeta {
	private Tarjeta() {
	}

	/** Nombre y macros a la izquierda, kcal a la derecha. El que llama agrega los renglones y el pie. */
	public static JPanel nueva(String nombre, Macros total) {
		JPanel t = new JPanel();
		t.setLayout(new BoxLayout(t, BoxLayout.Y_AXIS));
		t.setBackground(TemaFrancOS.color(Paleta.Neutro.CONTENIDO));
		t.setBorder(BorderFactory.createLineBorder(TemaFrancOS.color(Paleta.Neutro.LINEA)));
		JLabel n = new JLabel(nombre);
		n.setFont(TemaFrancOS.letra(14f, java.awt.Font.BOLD));
		JLabel k = new JLabel(String.valueOf(Math.round(total.kcal())));
		k.setFont(TemaFrancOS.letra(14f, java.awt.Font.BOLD));
		JPanel cab = fila(n, gris("P " + Math.round(total.proteinas()) + " · C " + Math.round(total.carbohidratos()) + " · G " + Math.round(total.grasas())), k, 10);
		cab.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, TemaFrancOS.color(Paleta.Neutro.LINEA)), cab.getBorder()));
		t.add(cab);
		return t;
	}

	/** Renglón con nombre y detalle en gris a la izquierda y kcal a la derecha; clic llama a alClic. */
	public static void renglon(JPanel tarjeta, String nombre, String detalle, double kcal, boolean sangria, Runnable alClic) {
		JPanel r = fila(new JLabel(nombre), detalle == null ? null : gris(detalle), new JLabel(String.valueOf(Math.round(kcal))), sangria ? 28 : 10);
		r.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		r.setToolTipText("Clic para cambiar los gramos o borrar");
		r.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				if (SwingUtilities.isLeftMouseButton(e)) alClic.run();
			}

			@Override
			public void mouseEntered(MouseEvent e) {
				r.setOpaque(true);
				r.setBackground(TemaFrancOS.color(Paleta.Neutro.FILA_ALTERNADA));
				r.repaint();
			}

			@Override
			public void mouseExited(MouseEvent e) {
				r.setOpaque(false);
				r.repaint();
			}
		});
		tarjeta.add(r);
	}

	/** Pie con línea arriba; las acciones (ver accion) se agregan al panel devuelto. */
	public static JPanel pie(JPanel tarjeta) {
		JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 2, 2));
		p.setOpaque(false);
		p.setBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, TemaFrancOS.color(Paleta.Neutro.LINEA)));
		p.setAlignmentX(Component.LEFT_ALIGNMENT);
		tarjeta.add(p);
		return p;
	}

	/** Botón sin borde, texto azul en mayúsculas, como «AGREGAR ALIMENTO». */
	public static JButton accion(String texto, Runnable alClic) {
		JButton b = new JButton(texto.toUpperCase(java.util.Locale.forLanguageTag("es")));
		b.putClientProperty("JButton.buttonType", "borderless");
		b.setForeground(TemaFrancOS.acento().texto());
		b.setFont(b.getFont().deriveFont(java.awt.Font.BOLD));
		b.addActionListener(e -> alClic.run());
		return b;
	}

	/** Diálogo de un alimento de x: cambiar los gramos o borrarlo. guardar recibe el consumo nuevo (sin items si era el último). */
	public static void editarItem(Component padre, Consumo x, int pos, Consumer<Consumo> guardar) {
		Item it = x.items().get(pos);
		String mostrado = String.valueOf(Math.round(it.gramos() * 10) / 10.0).replaceAll("\\.0$", "");
		JTextField g = new JTextField(mostrado, 8);
		g.addAncestorListener(new javax.swing.event.AncestorListener() {
			public void ancestorAdded(javax.swing.event.AncestorEvent e) { g.requestFocusInWindow(); g.selectAll(); }
			public void ancestorRemoved(javax.swing.event.AncestorEvent e) { }
			public void ancestorMoved(javax.swing.event.AncestorEvent e) { }
		});
		JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
		p.add(g);
		p.add(new JLabel("g"));
		Object[] opciones = {"Guardar", "Borrar", "Cancelar"};
		int r = JOptionPane.showOptionDialog(padre, p, it.nombre(), JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, opciones, opciones[0]);
		List<Item> items = new ArrayList<>(x.items());
		if (r == 1) items.remove(pos);
		else if (r == 0) {
			// el campo muestra gramos redondeados: sin tocarlo no se guarda nada (si no, 150,55 pasaría a 150,6)
			if (g.getText().equals(mostrado)) return;
			OptionalDouble nuevo = Parseo.gramos(g.getText());
			if (nuevo.isEmpty()) {
				JOptionPane.showMessageDialog(padre, Textos.GRAMOS_INVALIDOS);
				return;
			}
			if (nuevo.getAsDouble() == it.gramos()) return;
			items.set(pos, new Item(it.alimentoId(), it.nombre(), it.por100(), nuevo.getAsDouble()));
		} else return;
		guardar.accept(new Consumo(x.id(), x.fecha(), x.comida(), x.recetaId(), x.recetaNombre(), items));
	}

	private static JLabel gris(String t) {
		JLabel l = new JLabel(t);
		l.setForeground(TemaFrancOS.color(Paleta.Neutro.SECUNDARIO));
		return l;
	}

	/** Dos líneas a la izquierda (la segunda puede faltar) y un valor a la derecha. */
	private static JPanel fila(JComponent arriba, JComponent abajo, JComponent derecha, int izq) {
		JPanel col = new JPanel();
		col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
		col.setOpaque(false);
		col.add(arriba);
		if (abajo != null) col.add(abajo);
		JPanel r = new JPanel(new BorderLayout(8, 0));
		r.setOpaque(false);
		r.setBorder(BorderFactory.createEmptyBorder(6, izq, 6, 10));
		r.add(col, BorderLayout.CENTER);
		r.add(derecha, BorderLayout.EAST);
		r.setAlignmentX(Component.LEFT_ALIGNMENT);
		r.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, r.getPreferredSize().height));
		return r;
	}
}

package com.caloreitor.escritorio.hoy;

import com.caloreitor.app.logica.Asignacion;
import com.caloreitor.app.modelo.Configuracion;
import com.caloreitor.app.modelo.Consumo;
import com.caloreitor.app.modelo.Macros;
import com.caloreitor.app.modelo.Modo;
import com.caloreitor.app.modelo.Objetivo;
import com.caloreitor.escritorio.Sesion;
import com.caloreitor.app.logica.Textos;
import com.caloreitor.escritorio.comidas.BuscadorRapido;
import com.francos.ui.App;
import com.francos.ui.EstadoVacio;
import com.francos.ui.Paleta;
import com.francos.ui.TemaFrancOS;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.GridLayout;
import java.awt.Window;
import java.util.List;
import java.util.Optional;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

/** Resumen del día de hoy: kcal y macros contra el objetivo y entrenamiento; sin datos personales, un estado vacío que lleva a Configuración. */
public final class PestanaHoy extends JPanel {
	private final Sesion sesion;
	private final Runnable alCambiar;
	private final MedioCirculo kcal = new MedioCirculo("kcal", "kcal", Paleta.vivo(App.CALOREITOR, TemaFrancOS.oscuro()));
	private final MedioCirculo prot = new MedioCirculo("Proteínas", "g", Paleta.vivo(App.ZANCADEITOR, TemaFrancOS.oscuro()));
	private final MedioCirculo carb = new MedioCirculo("Carbohidratos", "g", Paleta.vivo(App.ESTUDIEITOR, TemaFrancOS.oscuro()));
	private final MedioCirculo gras = new MedioCirculo("Grasas", "g", Paleta.vivo(App.AJEDRECEITOR, TemaFrancOS.oscuro()));
	private final JLabel modo = new JLabel(" ");
	private final JLabel entrenamiento = new JLabel(" ");
	private final CardLayout cartas = new CardLayout();
	private String proximaComida;

	/** alCambiar se llama después de agregar algo, para que la ventana refresque todas las secciones; irAConfiguracion lo usa el estado vacío. */
	public PestanaHoy(Sesion sesion, Runnable alCambiar, Runnable irAConfiguracion) {
		this.sesion = sesion;
		this.alCambiar = alCambiar;
		setLayout(cartas);
		JPanel datos = new JPanel(new BorderLayout(0, 12));
		datos.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
		JPanel circulos = new JPanel(new GridLayout(1, 4, 8, 0));
		circulos.setOpaque(false);
		for (MedioCirculo m : List.of(kcal, prot, carb, gras)) circulos.add(m);
		JPanel texto = new JPanel(new GridLayout(0, 1, 0, 4));
		texto.setOpaque(false);
		texto.add(modo);
		texto.add(entrenamiento);
		JPanel centro = new JPanel(new BorderLayout(0, 12));
		centro.setOpaque(false);
		centro.add(circulos, BorderLayout.NORTH);
		// en NORTH los renglones quedan juntos en vez de repartirse en todo el alto
		JPanel arriba = new JPanel(new BorderLayout());
		arriba.setOpaque(false);
		arriba.add(texto, BorderLayout.NORTH);
		centro.add(arriba, BorderLayout.CENTER);
		datos.add(centro, BorderLayout.CENTER);
		add(datos, "datos");
		add(new EstadoVacio("Todavía no cargaste tus datos",
				"CALOREITOR calcula cuántas calorías y macros te tocan por día con tu peso, altura, edad y actividad. "
						+ "Cargalos una vez y acá vas a ver cuánto llevás comido hoy.",
				"Completar mis datos", irAConfiguracion), "vacio");
	}

	/** Abre el buscador para agregar a la próxima comida de hoy (la acción principal de la ventana). */
	public void agregar() {
		Window v = SwingUtilities.getWindowAncestor(this);
		BuscadorRapido.abrir(v, sesion, sesion.hoy(), proximaComida, alCambiar);
	}

	/** Texto del botón de agregar: «Agregar a almuerzo». Vale después de refrescar. */
	public String textoAgregar() {
		return "Agregar a " + proximaComida.toLowerCase();
	}

	public void refrescar() {
		String hoy = sesion.hoy().toString();
		Configuracion cfg = sesion.repo().configuracion();
		List<Consumo> consumos = sesion.repo().consumos(hoy);
		Macros comido = Macros.CERO;
		for (Consumo c : consumos) comido = comido.mas(c.macros());
		Optional<Objetivo> obj = sesion.objetivos().del(sesion.hoy());
		Macros o = obj.map(Objetivo::macros).orElse(new Macros(0, 0, 0, 0));
		kcal.valores(comido.kcal(), o.kcal());
		prot.valores(comido.proteinas(), o.proteinas());
		carb.valores(comido.carbohidratos(), o.carbohidratos());
		gras.valores(comido.grasas(), o.grasas());
		cartas.show(this, obj.isEmpty() ? "vacio" : "datos");
		modo.setText(cfg.modo() == Modo.AUTOMATICO ? "Objetivo automático" : "Objetivo manual");

		var e = Asignacion.para(sesion.hoy(), cfg.semana(), sesion.planes());
		List<String> hoyToca = new java.util.ArrayList<>();
		if (e.gym() != null) hoyToca.add("Gimnasio");
		if (e.running() != null) hoyToca.add("Running");
		if (e.plio() != null) hoyToca.add("Pliometría");
		entrenamiento.setText(hoyToca.isEmpty() ? "Descanso" : String.join(" · ", hoyToca));

		// la primera comida sin consumos; si todas tienen, la última
		List<String> comidas = cfg.comidas().isEmpty() ? Configuracion.porDefecto().comidas() : cfg.comidas();
		proximaComida = comidas.get(comidas.size() - 1);
		for (String c : comidas) {
			if (consumos.stream().noneMatch(x -> c.equals(x.comida()))) { proximaComida = c; break; }
		}
	}
}

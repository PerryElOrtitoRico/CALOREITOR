package com.caloreitor.escritorio;

import com.caloreitor.app.logica.Textos;
import com.caloreitor.escritorio.alimentos.PestanaAlimentos;
import com.caloreitor.escritorio.comidas.PestanaComidas;
import com.caloreitor.escritorio.config.PestanaConfiguracion;
import com.caloreitor.escritorio.infra.AjustesLocales;
import com.caloreitor.escritorio.planificador.PestanaPlanificador;
import com.caloreitor.escritorio.recetas.PestanaRecetas;
import com.caloreitor.escritorio.hoy.PestanaHoy;
import com.caloreitor.app.logica.ResumenPanel;
import com.caloreitor.app.red.PublicadorPanel;
import com.caloreitor.app.red.TransporteHttp;
import com.francos.ui.App;
import com.francos.ui.BarraHerramientas;
import com.francos.ui.BarraLateral;
import com.francos.ui.Glifo;
import com.francos.ui.Paleta;
import com.francos.ui.TemaFrancOS;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;

/** Ventana con la barra lateral de secciones y la barra de herramientas (Actualizar, agregar comida y avisos). */
public final class VentanaPrincipal extends JFrame {
	// al volver el foco no se relee más seguido que esto (cerrar un diálogo también devuelve el foco)
	private static final long MIN_MS_ENTRE_RELECTURAS = 5000;

	private final Sesion sesion;
	private final AjustesLocales ajustes;
	private final PestanaHoy hoy;
	private final PestanaComidas comidas;
	private final PestanaRecetas recetas;
	private final PestanaAlimentos alimentos;
	private final PestanaPlanificador planificador;
	private final PestanaConfiguracion configuracion;
	private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", Locale.forLanguageTag("es"));

	private final CardLayout cartas = new CardLayout();
	private final JPanel centro = new JPanel(cartas);
	private final BarraLateral lateral = new BarraLateral();
	private final BarraHerramientas herramientas = new BarraHerramientas("Hoy");
	private final JButton actualizar = new JButton("Actualizar");
	private final JButton agregar;
	private final JLabel estado = new JLabel(" ");
	// Cubre toda la ventana mientras se relee: come el mouse y se queda con el teclado.
	private final JPanel vidrio = new JPanel(new java.awt.GridBagLayout());
	private long ultimaLectura = System.currentTimeMillis();

	public VentanaPrincipal(Sesion sesion, AjustesLocales ajustes) {
		super(Textos.TITULO);
		this.sesion = sesion;
		this.ajustes = ajustes;
		hoy = new PestanaHoy(sesion, this::refrescar, () -> lateral.elegir("Configuración"));
		comidas = new PestanaComidas(sesion, this::refrescar);
		recetas = new PestanaRecetas(sesion, this::refrescar);
		alimentos = new PestanaAlimentos(sesion, this::refrescar);
		planificador = new PestanaPlanificador(sesion, this::refrescar);
		configuracion = new PestanaConfiguracion(sesion, ajustes, this::refrescar);
		Color c = Paleta.vivo(App.CALOREITOR, TemaFrancOS.oscuro());
		lateral.grupo("CALOREITOR");
		seccion("Hoy", Glifo.HOY, c, hoy);
		seccion("Comidas", Glifo.REGISTRO, c, comidas);
		seccion("Recetas", Glifo.LIBRO, c, recetas);
		seccion("Alimentos", Glifo.RESUMEN, c, alimentos);
		seccion("Planificador", Glifo.CALENDARIO, c, planificador);
		seccion("Configuración", Glifo.AJUSTES, c, configuracion);
		lateral.alElegir(n -> {
			cartas.show(centro, n);
			herramientas.setTitulo(n);
		});
		agregar = TemaFrancOS.botonPrincipal("Agregar");
		agregar.addActionListener(e -> hoy.agregar());
		// Box y no FlowLayout: su alto es el de los botones, así la barra los centra en vertical
		javax.swing.Box botones = javax.swing.Box.createHorizontalBox();
		botones.add(actualizar);
		botones.add(javax.swing.Box.createHorizontalStrut(8));
		botones.add(agregar);
		herramientas.setExtra(botones);
		JPanel derecha = new JPanel(new BorderLayout());
		derecha.add(herramientas, BorderLayout.NORTH);
		derecha.add(centro, BorderLayout.CENTER);
		vidrio.setOpaque(false);
		vidrio.add(estado);
		vidrio.addMouseListener(new java.awt.event.MouseAdapter() { });
		vidrio.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() { });
		vidrio.setFocusTraversalKeysEnabled(false); // Tab no debe sacar el foco del vidrio
		vidrio.addKeyListener(new java.awt.event.KeyAdapter() {
			@Override public void keyPressed(java.awt.event.KeyEvent e) { e.consume(); }
			@Override public void keyReleased(java.awt.event.KeyEvent e) { e.consume(); }
			@Override public void keyTyped(java.awt.event.KeyEvent e) { e.consume(); }
		});
		vidrio.setFocusable(true);
		setGlassPane(vidrio);
		actualizar.addActionListener(e -> releer());
		add(lateral, BorderLayout.WEST);
		add(derecha, BorderLayout.CENTER);
		addWindowListener(new WindowAdapter() {
			@Override
			public void windowActivated(WindowEvent e) {
				if (System.currentTimeMillis() - ultimaLectura > MIN_MS_ENTRE_RELECTURAS) releer();
			}
		});
		var icono = VentanaPrincipal.class.getResource("/caloreitor.png");
		if (icono != null) setIconImage(new javax.swing.ImageIcon(icono).getImage());
		setDefaultCloseOperation(EXIT_ON_CLOSE);
		setSize(1160, 720);
		setLocationRelativeTo(null);
		refrescar();
		publicar();
	}

	private void seccion(String nombre, Glifo glifo, Color color, JPanel panel) {
		lateral.seccion(nombre, glifo, color);
		centro.add(panel, nombre);
	}

	/** Redibuja las secciones con lo que ya está en memoria. */
	public void refrescar() {
		herramientas.setContexto(FECHA.format(sesion.hoy()));
		hoy.refrescar();
		agregar.setText(hoy.textoAgregar());
		comidas.refrescar();
		recetas.refrescar();
		alimentos.refrescar();
		planificador.refrescar();
		configuracion.refrescar();
	}

	/** Relee los archivos fuera del hilo de la interfaz y después redibuja. */
	public void releer() {
		if (!actualizar.isEnabled()) return;
		// se deshabilita ya, no en empezarLectura (que corre después): dos releer seguidos lanzaban dos lecturas
		actualizar.setEnabled(false);
		// Primero se suelta el foco: si un campo de gramos tiene una edición sin guardar, su focusLost la guarda ahora,
		// con leyendo todavía en false. El resto va por invokeLater para correr después de esos eventos de foco.
		java.awt.KeyboardFocusManager.getCurrentKeyboardFocusManager().clearFocusOwner();
		javax.swing.SwingUtilities.invokeLater(this::empezarLectura);
	}

	private void empezarLectura() {
		sesion.leyendo(true);
		actualizar.setEnabled(false);
		estado.setText("Leyendo…");
		vidrio.setVisible(true);
		vidrio.requestFocusInWindow();
		new SwingWorker<Void, Void>() {
			@Override
			protected Void doInBackground() {
				sesion.recargar();
				return null;
			}

			@Override
			protected void done() {
				boolean anduvo = false;
				try {
					get();
					herramientas.setAviso(null);
					anduvo = true;
				} catch (Exception e) {
					herramientas.setAviso("No se pudo leer la carpeta");
					herramientas.setToolTipText(String.valueOf(e.getCause()));
				}
				ultimaLectura = System.currentTimeMillis();
				actualizar.setEnabled(true);
				vidrio.setVisible(false);
				sesion.leyendo(false);
				refrescar();
				if (anduvo) publicar();
			}
		}.execute();
	}

	/** Manda al panel los últimos 14 días. El resumen se arma acá (el repositorio es del hilo de la interfaz); el envío va en otro hilo y, si falla, avisa con la píldora de la barra. */
	private void publicar() {
		var conexion = ajustes.conexionPanel();
		if (!conexion.enviar()) return;
		var dias = ResumenPanel.dias(sesion.repo(), sesion.hoy(), 14);
		Thread t = new Thread(() -> {
			try {
				// publicar no lanza por errores de red: si no llegaron todos los días, el Panel no respondió
				boolean llegaron = new PublicadorPanel(new TransporteHttp(), conexion).publicar(dias) == dias.size();
				SwingUtilities.invokeLater(() -> herramientas.setAviso(llegaron ? null : "Panel sin conexión"));
			} catch (RuntimeException e) {
				SwingUtilities.invokeLater(() -> herramientas.setAviso("Panel sin conexión"));
				// sin token, sin URL y sin stack trace
				System.err.println("CALOREITOR: falló la publicación al panel (" + e.getClass().getSimpleName() + ")");
			}
		}, "publicar-panel");
		t.setDaemon(true);
		t.start();
	}
}

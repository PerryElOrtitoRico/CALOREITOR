package com.caloreitor.app.ui;

import android.content.Context;
import android.text.InputType;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.widget.AppCompatEditText;
import androidx.core.content.ContextCompat;
import com.caloreitor.app.R;
import com.caloreitor.app.logica.Cuentas;
import com.caloreitor.app.logica.Parseo;
import com.caloreitor.app.logica.Textos;
import com.caloreitor.app.modelo.Alimento;
import com.caloreitor.app.modelo.Consumo;
import com.caloreitor.app.modelo.Item;
import com.caloreitor.app.modelo.Macros;
import com.google.android.material.button.MaterialButton;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;
import java.util.UUID;
import java.util.function.Consumer;

/** Piezas de pantalla armadas en código: renglones, botones y los diálogos chicos. */
final class Ui {
	private Ui() {
	}

	static int dp(Context c, float v) {
		return Math.round(TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, v, c.getResources().getDisplayMetrics()));
	}

	static TextView texto(Context c, CharSequence t, boolean secundario, boolean negrita) {
		TextView v = new TextView(c);
		v.setText(t);
		v.setTextSize(TypedValue.COMPLEX_UNIT_SP, secundario ? 13 : 15);
		v.setTextColor(ContextCompat.getColor(c, secundario ? R.color.secundario : R.color.texto));
		if (negrita) v.setTypeface(v.getTypeface(), android.graphics.Typeface.BOLD);
		return v;
	}

	static MaterialButton boton(Context c, String t, View.OnClickListener alTocar) {
		MaterialButton b = new MaterialButton(c);
		b.setText(t);
		b.setOnClickListener(alTocar);
		return b;
	}

	/** Renglón horizontal con padding vertical cómodo para el dedo (48 dp de alto como mínimo). */
	static LinearLayout renglon(Context c) {
		LinearLayout l = new LinearLayout(c);
		l.setOrientation(LinearLayout.HORIZONTAL);
		l.setGravity(Gravity.CENTER_VERTICAL);
		l.setMinimumHeight(dp(c, 48));
		return l;
	}

	static void pesar(View v) {
		v.setLayoutParams(new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1));
	}

	/** Línea fina entre secciones. */
	static View separador(Context c) {
		View v = new View(c);
		v.setBackgroundColor(ContextCompat.getColor(c, R.color.borde));
		v.setLayoutParams(new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(c, 1)));
		return v;
	}

	static EditText campo(Context c, String valor, boolean numero) {
		EditText e = new AppCompatEditText(c);
		e.setText(valor);
		e.setSingleLine();
		e.setInputType(numero ? InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL : InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
		return e;
	}

	static void aviso(Context c, String mensaje) {
		Toast.makeText(c, mensaje, Toast.LENGTH_LONG).show();
	}

	static void pedirGramos(Context c, String titulo, double actual, Consumer<Double> alAceptar) {
		pedirGramos(c, titulo, actual, alAceptar, null);
	}

	/** Pide gramos con el valor actual; llama a alAceptar solo con un número mayor que 0 y distinto del actual. Con alBorrar suma el botón «Borrar». */
	static void pedirGramos(Context c, String titulo, double actual, Consumer<Double> alAceptar, Runnable alBorrar) {
		String mostrado = com.caloreitor.app.logica.Formato.gramos(actual);
		EditText e = campo(c, mostrado, true);
		e.selectAll();
		AlertDialog.Builder b = new AlertDialog.Builder(c).setTitle(titulo).setMessage("Gramos").setView(conMargen(c, e))
				.setPositiveButton("Guardar", (x, i) -> {
					// el campo muestra gramos redondeados: sin tocarlo no se guarda nada (si no, 150,55 pasaría a 150,6)
					if (e.getText().toString().equals(mostrado)) return;
					OptionalDouble g = Parseo.gramos(e.getText().toString());
					if (g.isEmpty()) aviso(c, Textos.GRAMOS_INVALIDOS);
					else if (g.getAsDouble() != actual) alAceptar.accept(g.getAsDouble());
				}).setNegativeButton("Cancelar", null);
		if (alBorrar != null) b.setNeutralButton("Borrar", (x, i) -> alBorrar.run());
		AlertDialog d = b.create();
		d.getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_VISIBLE);
		d.show();
	}

	/** Diálogo de un alimento de x: cambiar los gramos o borrarlo. guardar recibe el consumo nuevo (sin items si era el último). */
	static void editarItem(Context c, Consumo x, int pos, Consumer<Consumo> guardar) {
		Item it = x.items().get(pos);
		List<Item> items = new ArrayList<>(x.items());
		pedirGramos(c, it.nombre(), it.gramos(), g -> {
			items.set(pos, new Item(it.alimentoId(), it.nombre(), it.por100(), g));
			guardar.accept(new Consumo(x.id(), x.fecha(), x.comida(), x.recetaId(), x.recetaNombre(), items));
		}, () -> {
			items.remove(pos);
			guardar.accept(new Consumo(x.id(), x.fecha(), x.comida(), x.recetaId(), x.recetaNombre(), items));
		});
	}

	/** Tarjeta de una comida (estilo MyFitnessPal): nombre y macros a la izquierda, kcal a la derecha. El que llama agrega renglones y pie. */
	static LinearLayout tarjeta(Context c, String nombre, Macros total) {
		LinearLayout t = new LinearLayout(c);
		t.setOrientation(LinearLayout.VERTICAL);
		t.setBackgroundResource(R.drawable.fondo_tarjeta);
		LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
		lp.topMargin = dp(c, 12);
		t.setLayoutParams(lp);
		LinearLayout cab = renglon(c);
		cab.setPadding(dp(c, 12), dp(c, 6), dp(c, 12), dp(c, 6));
		LinearLayout col = new LinearLayout(c);
		col.setOrientation(LinearLayout.VERTICAL);
		TextView n = texto(c, nombre, false, true);
		n.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
		col.addView(n);
		col.addView(texto(c, "P " + Math.round(total.proteinas()) + " · C " + Math.round(total.carbohidratos()) + " · G " + Math.round(total.grasas()), true, false));
		pesar(col);
		cab.addView(col);
		TextView k = texto(c, String.valueOf(Math.round(total.kcal())), false, true);
		k.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
		cab.addView(k);
		t.addView(cab);
		t.addView(separador(c));
		return t;
	}

	/** Renglón tocable de la tarjeta: nombre y detalle en gris a la izquierda, kcal a la derecha. */
	static View renglonAlimento(Context c, String nombre, String detalle, double kcal, boolean sangria, View.OnClickListener alTocar) {
		LinearLayout r = renglon(c);
		r.setPadding(dp(c, sangria ? 28 : 12), dp(c, 6), dp(c, 12), dp(c, 6));
		LinearLayout col = new LinearLayout(c);
		col.setOrientation(LinearLayout.VERTICAL);
		col.addView(texto(c, nombre, false, false));
		if (detalle != null) col.addView(texto(c, detalle, true, false));
		pesar(col);
		r.addView(col);
		if (kcal >= 0) r.addView(texto(c, String.valueOf(Math.round(kcal)), false, false));
		tocable(r, alTocar);
		return r;
	}

	/** Pie de la tarjeta: separador y un renglón donde van las acciones. */
	static LinearLayout pie(Context c, LinearLayout tarjeta) {
		tarjeta.addView(separador(c));
		LinearLayout p = renglon(c);
		tarjeta.addView(p);
		return p;
	}

	/** Acción de texto azul en mayúsculas, como «AGREGAR ALIMENTO». */
	static TextView accion(Context c, String t, boolean habilitada, View.OnClickListener alTocar) {
		TextView v = texto(c, t.toUpperCase(java.util.Locale.forLanguageTag("es")), false, true);
		v.setTextColor(ContextCompat.getColor(c, habilitada ? R.color.foco : R.color.secundario));
		v.setPadding(dp(c, 12), dp(c, 12), dp(c, 12), dp(c, 12));
		if (habilitada) tocable(v, alTocar);
		return v;
	}

	private static void tocable(View v, View.OnClickListener alTocar) {
		TypedValue tv = new TypedValue();
		v.getContext().getTheme().resolveAttribute(android.R.attr.selectableItemBackground, tv, true);
		v.setBackgroundResource(tv.resourceId);
		v.setOnClickListener(alTocar);
	}

	static View conMargen(Context c, View v) {
		LinearLayout l = new LinearLayout(c);
		l.setPadding(dp(c, 20), dp(c, 8), dp(c, 20), 0);
		l.addView(v, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
		return l;
	}

	/**
	 * Nombre y valores por 100 g de un alimento propio. Con previo edita: conserva el id si es propio y trae id nuevo si
	 * era base (la edición de uno base queda como copia propia con el mismo nombre, que la búsqueda prefiere).
	 */
	static void pedirAlimento(Context c, String nombreInicial, Alimento previo, Consumer<Alimento> alAceptar) {
		EditText nombre = campo(c, nombreInicial, false);
		String[] et = {"kcal por 100 g", "Proteínas (g) por 100 g", "Carbohidratos (g) por 100 g", "Grasas (g) por 100 g"};
		double[] ini = new double[4];
		if (previo != null) {
			Macros m = previo.por100();
			ini = new double[] {m.kcal(), m.proteinas(), m.carbohidratos(), m.grasas()};
		}
		LinearLayout col = new LinearLayout(c);
		col.setOrientation(LinearLayout.VERTICAL);
		col.addView(texto(c, "Nombre", true, false));
		col.addView(nombre);
		EditText[] v = new EditText[4];
		for (int i = 0; i < 4; i++) {
			v[i] = campo(c, previo == null ? "0" : com.caloreitor.app.logica.Formato.gramos(ini[i]), true);
			col.addView(texto(c, et[i], true, false));
			col.addView(v[i]);
		}
		android.widget.ScrollView s = new android.widget.ScrollView(c);
		s.addView(col);
		AlertDialog d = new AlertDialog.Builder(c).setTitle(previo == null ? "Alimento nuevo" : "Editar alimento").setView(conMargen(c, s))
				.setPositiveButton("Guardar", null).setNegativeButton("Cancelar", null).create();
		d.setOnShowListener(x -> d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(b -> {
			double[] n = new double[4];
			boolean ok = !nombre.getText().toString().isBlank();
			for (int i = 0; i < 4 && ok; i++) {
				OptionalDouble o = Cuentas.numero(v[i].getText().toString());
				ok = o.isPresent();
				if (ok) n[i] = o.getAsDouble();
			}
			if (!ok) {
				aviso(c, "Escribí un nombre y números (0 o más) en los cuatro valores.");
				return;
			}
			String id = previo != null && !previo.base() ? previo.id() : UUID.randomUUID().toString();
			d.dismiss();
			alAceptar.accept(new Alimento(id, nombre.getText().toString().trim(), new Macros(n[0], n[1], n[2], n[3]),
					previo == null ? null : previo.porcionNombre(), previo == null ? null : previo.porcionGramos(), false));
		}));
		d.show();
	}
}

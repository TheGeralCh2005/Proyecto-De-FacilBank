(function () {
  var NS = 'http://www.w3.org/2000/svg';
  var reducido = window.matchMedia('(prefers-reduced-motion: reduce)').matches;

  function fmt(n, dec) {
    return Number(n).toLocaleString('en-US', {
      minimumFractionDigits: dec === undefined ? 2 : dec,
      maximumFractionDigits: dec === undefined ? 2 : dec
    });
  }

  function crear(tag, attrs) {
    var el = document.createElementNS(NS, tag);
    Object.keys(attrs || {}).forEach(function (k) { el.setAttribute(k, attrs[k]); });
    return el;
  }

  function leerDatos(el) {
    try { return JSON.parse(el.dataset.datos); } catch (e) { return null; }
  }

  function dibujarSerie(el) {
    var d = leerDatos(el);
    if (!d?.etiquetas?.length) { return; }
    var w = 640, h = 260, izq = 58, der = 16, arr = 18, aba = 34;
    var ancho = w - izq - der, alto = h - arr - aba;
    el.setAttribute('viewBox', '0 0 ' + w + ' ' + h);
    el.innerHTML = '';
    var todos = d.ingresos.concat(d.egresos).map(Number);
    var max = Math.max.apply(null, todos.concat([1]));
    var paso = d.etiquetas.length > 1 ? ancho / (d.etiquetas.length - 1) : 0;
    var y = function (v) { return arr + alto - (Number(v) / max) * alto; };
    var x = function (i) { return izq + i * paso; };

    for (var g = 0; g <= 4; g++) {
      var yg = arr + (alto / 4) * g;
      el.appendChild(crear('line', { x1: izq, y1: yg, x2: w - der, y2: yg, class: 'eje' }));
      var t = crear('text', { x: izq - 8, y: yg + 4, class: 'texto', 'text-anchor': 'end' });
      t.textContent = fmt(max - (max / 4) * g, 0);
      el.appendChild(t);
    }
    d.etiquetas.forEach(function (et, i) {
      var t = crear('text', { x: x(i), y: h - 12, class: 'texto', 'text-anchor': 'middle' });
      t.textContent = et;
      el.appendChild(t);
    });

    function ruta(valores) {
      return valores.map(function (v, i) { return (i === 0 ? 'M' : 'L') + x(i) + ' ' + y(v); }).join(' ');
    }
    var areaIngreso = ruta(d.ingresos) + ' L' + x(d.ingresos.length - 1) + ' ' + (arr + alto)
      + ' L' + izq + ' ' + (arr + alto) + ' Z';
    el.appendChild(crear('path', { d: areaIngreso, class: 'area-ingreso' }));

    [['ingresos', 'linea-ingreso', 'var(--ingreso)'], ['egresos', 'linea-egreso', 'var(--egreso)']]
      .forEach(function (serie) {
        var p = crear('path', { d: ruta(d[serie[0]]), class: serie[1] });
        el.appendChild(p);
        if (!reducido && p.getTotalLength) {
          var largo = p.getTotalLength();
          p.style.setProperty('--largo', largo);
          p.style.strokeDasharray = serie[0] === 'egresos' ? '5 4' : largo;
          if (serie[0] === 'ingresos') {
            p.style.strokeDashoffset = largo;
            p.style.animation = 'trazo 1.1s ease forwards';
          }
        }
        d[serie[0]].forEach(function (v, i) {
          var c = crear('circle', { cx: x(i), cy: y(v), r: 4, class: 'punto', stroke: serie[2] });
          var titulo = crear('title', {});
          titulo.textContent = d.etiquetas[i] + ' · S/ ' + fmt(v);
          c.appendChild(titulo);
          el.appendChild(c);
        });
      });
  }

  function dibujarBarras(el) {
    var d = leerDatos(el);
    if (!d?.length) { return; }
    var w = 560, h = 240, izq = 56, der = 12, arr = 14, aba = 40;
    var ancho = w - izq - der, alto = h - arr - aba;
    el.setAttribute('viewBox', '0 0 ' + w + ' ' + h);
    el.innerHTML = '';
    var max = Math.max.apply(null, d.map(function (x) { return Number(x.valor); }).concat([1]));
    var paso = ancho / d.length;
    var grosor = Math.min(paso * 0.55, 60);
    for (var g = 0; g <= 4; g++) {
      var yg = arr + (alto / 4) * g;
      el.appendChild(crear('line', { x1: izq, y1: yg, x2: w - der, y2: yg, class: 'eje' }));
      var t = crear('text', { x: izq - 8, y: yg + 4, class: 'texto', 'text-anchor': 'end' });
      t.textContent = fmt(max - (max / 4) * g, 0);
      el.appendChild(t);
    }
    d.forEach(function (item, i) {
      var altura = (Number(item.valor) / max) * alto;
      var x = izq + paso * i + (paso - grosor) / 2;
      var barra = crear('rect', {
        x: x, y: arr + alto - altura, width: grosor, height: Math.max(altura, 1), rx: 6, class: 'barra'
      });
      var titulo = crear('title', {});
      titulo.textContent = item.etiqueta + ': ' + fmt(item.valor);
      barra.appendChild(titulo);
      el.appendChild(barra);
      var et = crear('text', { x: x + grosor / 2, y: h - 20, class: 'texto', 'text-anchor': 'middle' });
      et.textContent = item.etiqueta.length > 14 ? item.etiqueta.slice(0, 13) + '…' : item.etiqueta;
      el.appendChild(et);
      var vt = crear('text', { x: x + grosor / 2, y: h - 6, class: 'texto', 'text-anchor': 'middle' });
      vt.textContent = fmt(item.valor, 0);
      el.appendChild(vt);
    });
  }

  function dibujarAnillo(el) {
    var d = leerDatos(el);
    if (!d) { return; }
    var colores = ['#16324f', '#1e88e5', '#1b7f4b', '#b3382c', '#1d4a7a', '#22c7a9'];
    var total = d.reduce(function (s, x) { return s + Number(x.valor); }, 0);
    var size = 220, r = 86, grosor = 26, centro = size / 2;
    el.setAttribute('viewBox', '0 0 ' + size + ' ' + size);
    el.innerHTML = '';
    el.appendChild(crear('circle', {
      cx: centro, cy: centro, r: r, fill: 'none', stroke: '#e6ecf3', 'stroke-width': grosor
    }));
    if (total <= 0) {
      var vacio = crear('text', { x: centro, y: centro + 5, class: 'texto', 'text-anchor': 'middle' });
      vacio.textContent = 'Sin datos';
      el.appendChild(vacio);
      return;
    }
    var circunferencia = 2 * Math.PI * r;
    var acumulado = 0;
    d.forEach(function (item, i) {
      var porcion = Number(item.valor) / total;
      if (porcion <= 0) { return; }
      var arco = crear('circle', {
        cx: centro, cy: centro, r: r, fill: 'none',
        stroke: colores[i % colores.length], 'stroke-width': grosor,
        'stroke-dasharray': (porcion * circunferencia) + ' ' + circunferencia,
        'stroke-dashoffset': -acumulado * circunferencia,
        transform: 'rotate(-90 ' + centro + ' ' + centro + ')'
      });
      var titulo = crear('title', {});
      titulo.textContent = item.etiqueta + ': ' + Math.round(porcion * 100) + '%';
      arco.appendChild(titulo);
      el.appendChild(arco);
      acumulado += porcion;
    });
    var valor = crear('text', { x: centro, y: centro - 2, class: 'texto', 'text-anchor': 'middle' });
    valor.setAttribute('style', 'font-size:20px;font-weight:700;fill:var(--texto)');
    valor.textContent = fmt(total, 0);
    el.appendChild(valor);
    var pie = crear('text', { x: centro, y: centro + 18, class: 'texto', 'text-anchor': 'middle' });
    pie.textContent = el.dataset.pie || 'total';
    el.appendChild(pie);

    var lista = el.dataset.detalle ? document.querySelector(el.dataset.detalle) : null;
    if (lista) {
      lista.innerHTML = '';
      d.forEach(function (item, i) {
        var fila = document.createElement('div');
        var marca = document.createElement('span');
        marca.className = 'marca-color';
        marca.style.background = colores[i % colores.length];
        var texto = document.createElement('span');
        texto.textContent = item.etiqueta;
        var valorEl = document.createElement('b');
        valorEl.textContent = fmt(item.valor, 0);
        fila.appendChild(marca);
        fila.appendChild(texto);
        fila.appendChild(valorEl);
        lista.appendChild(fila);
      });
    }
  }

  document.querySelectorAll('[data-grafico]').forEach(function (el) {
    var tipo = el.dataset.grafico;
    if (tipo === 'serie') { dibujarSerie(el); }
    if (tipo === 'barras') { dibujarBarras(el); }
    if (tipo === 'anillo') { dibujarAnillo(el); }
  });

  document.querySelectorAll('[data-contar]').forEach(function (el) {
    var destino = Number.parseFloat(el.dataset.contar);
    if (Number.isNaN(destino) || reducido) { return; }
    var decimales = 'entero' in el.dataset ? 0 : 2;
    var inicio = null;
    function paso(t) {
      if (inicio === null) { inicio = t; }
      var p = Math.min((t - inicio) / 900, 1);
      el.textContent = fmt(destino * (1 - Math.pow(1 - p, 3)), decimales);
      if (p < 1) { requestAnimationFrame(paso); }
    }
    requestAnimationFrame(paso);
  });

  document.querySelectorAll('.aviso.ok').forEach(function (aviso) {
    setTimeout(function () { aviso.classList.add('oculto'); }, 7000);
  });

  var ver = document.getElementById('ver-clave');
  if (ver) {
    ver.addEventListener('click', function () {
      var campo = document.getElementById('password');
      var mostrar = campo.type === 'password';
      campo.type = mostrar ? 'text' : 'password';
      ver.setAttribute('aria-pressed', mostrar ? 'true' : 'false');
      ver.setAttribute('aria-label', mostrar ? 'Ocultar contraseña' : 'Mostrar contraseña');
      campo.focus();
    });
  }

  var acceso = document.querySelector('form[data-acceso]');
  if (acceso) {
    var aviso = acceso.querySelector('[data-bloq-mayus]');
    var clave = acceso.querySelector('#password');
    var usuarioCampo = acceso.querySelector('#username');
    var recordar = acceso.querySelector('[data-recordar]');
    ['keydown', 'keyup'].forEach(function (ev) {
      clave.addEventListener(ev, function (e) {
        if (e.getModifierState) { aviso.hidden = !e.getModifierState('CapsLock'); }
      });
    });
    clave.addEventListener('blur', function () { aviso.hidden = true; });
    try {
      var guardado = localStorage.getItem('fb-usuario');
      if (guardado) {
        recordar.checked = true;
        if (!usuarioCampo.value) { usuarioCampo.value = guardado; }
      }
    } catch (err) { }
    if (usuarioCampo.value) { clave.focus(); }
    acceso.addEventListener('submit', function () {
      try {
        if (recordar.checked) { localStorage.setItem('fb-usuario', usuarioCampo.value.trim()); } else { localStorage.removeItem('fb-usuario'); }
      } catch (err) { }
    });
  }

  var dialogo = document.getElementById('dialogo');
  var pendiente = null;
  if (dialogo) {
    var texto = dialogo.querySelector('[data-texto]');
    document.querySelectorAll('[data-confirmar]').forEach(function (f) {
      f.addEventListener('submit', function (e) {
        if (f.dataset.confirmado === 'si') { return; }
        e.preventDefault();
        if (!f.checkValidity()) { f.reportValidity(); return; }
        texto.textContent = f.dataset.confirmar.replace(/\{(\w+)\}/g, function (_, nombre) {
          var campo = f.elements[nombre];
          if (!campo) { return ''; }
          var valor = campo.value;
          if (nombre.startsWith('monto')) {
            var numero = Number.parseFloat(valor);
            return Number.isNaN(numero) ? valor : fmt(numero);
          }
          return valor;
        });
        pendiente = f;
        dialogo.showModal();
      });
    });
    dialogo.querySelector('[data-cancelar]').addEventListener('click', function () {
      dialogo.close();
      pendiente = null;
    });
    dialogo.querySelector('[data-aceptar]').addEventListener('click', function (e) {
      e.currentTarget.disabled = true;
      e.currentTarget.classList.add('cargando');
      if (pendiente) {
        pendiente.dataset.confirmado = 'si';
        if (typeof pendiente.requestSubmit === 'function') {
          pendiente.requestSubmit();
        } else {
          pendiente.submit();
        }
      }
    });
  }

  document.addEventListener('submit', function (e) {
    var f = e.target;
    if ('confirmar' in f.dataset && f.dataset.confirmado !== 'si') { return; }
    if ('sinCarga' in f.dataset) { return; }
    f.querySelectorAll('button[type=submit]').forEach(function (b) {
      setTimeout(function () { b.disabled = true; b.classList.add('cargando'); }, 0);
    });
  });

  var sim = document.getElementById('simulador');
  if (sim) {
    var tasa = Number.parseFloat(sim.dataset.tasa) / 100 / 12;
    var monto = document.getElementById('monto');
    var rango = document.getElementById('rango');
    var plazo = document.getElementById('plazo');
    var cuotaEl = document.getElementById('sim-cuota');
    var totalEl = document.getElementById('sim-total');
    var calcular = function () {
      var m = Number.parseFloat(monto.value);
      var n = Number.parseInt(plazo.value, 10);
      if (Number.isNaN(m) || Number.isNaN(n) || m <= 0) {
        cuotaEl.textContent = '0.00';
        totalEl.textContent = '0.00';
        return;
      }
      var cuota = tasa === 0 ? m / n : m * tasa / (1 - Math.pow(1 + tasa, -n));
      cuotaEl.textContent = fmt(cuota);
      totalEl.textContent = fmt(cuota * n);
    };
    monto.addEventListener('input', function () {
      if (monto.value !== '') { rango.value = monto.value; }
      calcular();
    });
    rango.addEventListener('input', function () { monto.value = rango.value; calcular(); });
    plazo.addEventListener('change', calcular);
    calcular();
  }

  var buscador = document.getElementById('buscador-tabla');
  if (buscador) {
    buscador.addEventListener('input', function () {
      var texto = buscador.value.trim().toLowerCase();
      var filas = document.querySelectorAll('[data-filtrable] tbody tr');
      var visibles = 0;
      filas.forEach(function (fila) {
        if ('vacio' in fila.dataset) { return; }
        var coincide = fila.textContent.toLowerCase().includes(texto);
        fila.style.display = coincide ? '' : 'none';
        if (coincide) { visibles++; }
      });
      var aviso = document.getElementById('sin-coincidencias');
      if (aviso) { aviso.hidden = visibles !== 0; }
    });
  }

  document.querySelectorAll('[data-imprimir]').forEach(function (b) {
    b.addEventListener('click', function () { window.print(); });
  });

  document.querySelectorAll('form[data-foto]').forEach(function (form) {
    var input = form.querySelector('input[type=file]');
    var img = form.querySelector('[data-foto-img]');
    var iniciales = form.querySelector('[data-foto-iniciales]');
    var reposo = form.querySelector('[data-foto-reposo]');
    var barra = form.querySelector('[data-foto-barra]');
    var titulo = form.querySelector('[data-foto-titulo]');
    var detalle = form.querySelector('[data-foto-detalle]');
    var error = form.querySelector('[data-foto-error]');
    var cancelar = form.querySelector('[data-foto-cancelar]');
    var original = { src: img.getAttribute('src'), oculto: img.hidden };
    var tipos = ['image/jpeg', 'image/png', 'image/webp'];
    var url = null;
    function restaurar() {
      if (url) { URL.revokeObjectURL(url); url = null; }
      input.value = '';
      if (original.src) { img.src = original.src; } else { img.removeAttribute('src'); }
      img.hidden = original.oculto;
      if (iniciales) { iniciales.hidden = false; }
      barra.hidden = true;
      reposo.hidden = false;
    }
    function elegir(archivo) {
      error.hidden = true;
      if (!archivo) { restaurar(); return; }
      var problema = tipos.indexOf(archivo.type) < 0 ? 'Formato no permitido. Usa una imagen JPG, PNG o WEBP.'
        : archivo.size > 2 * 1024 * 1024 ? 'La imagen pesa ' + (archivo.size / 1048576).toFixed(1) + ' MB. El máximo es 2 MB.' : null;
      if (problema) { restaurar(); error.textContent = problema; error.hidden = false; return; }
      if (url) { URL.revokeObjectURL(url); }
      url = URL.createObjectURL(archivo);
      img.src = url;
      img.hidden = false;
      if (iniciales) { iniciales.hidden = true; }
      titulo.textContent = archivo.name;
      detalle.textContent = 'Vista previa · ' + Math.max(1, Math.round(archivo.size / 1024)) + ' KB';
      reposo.hidden = true;
      barra.hidden = false;
    }
    input.addEventListener('change', function () { elegir(input.files[0]); });
    cancelar.addEventListener('click', restaurar);
    ['dragenter', 'dragover'].forEach(function (ev) {
      form.addEventListener(ev, function (e) { e.preventDefault(); form.classList.add('encima'); });
    });
    ['dragleave', 'drop'].forEach(function (ev) {
      form.addEventListener(ev, function (e) {
        if (ev === 'dragleave' && form.contains(e.relatedTarget)) { return; }
        e.preventDefault();
        form.classList.remove('encima');
      });
    });
    form.addEventListener('drop', function (e) {
      var archivo = e.dataTransfer.files[0];
      if (!archivo) { return; }
      var dt = new DataTransfer();
      dt.items.add(archivo);
      input.files = dt.files;
      elegir(archivo);
    });
  });

  var botonReniec = document.querySelector('[data-reniec]');
  if (botonReniec) {
    botonReniec.addEventListener('click', function () {
      var dni = document.getElementById('dni');
      var estado = document.querySelector('[data-reniec-estado]');
      if (!/^\d{8}$/.test(dni.value.trim())) {
        estado.textContent = 'Escribe un DNI de 8 dígitos.';
        dni.focus();
        return;
      }
      botonReniec.disabled = true;
      estado.textContent = 'Consultando RENIEC…';
      fetch(botonReniec.dataset.url + '?dni=' + encodeURIComponent(dni.value.trim()), { headers: { Accept: 'application/json' } })
        .then(function (r) { return r.json(); })
        .then(function (d) {
          if (d.ok) {
            document.getElementById('nombres').value = d.nombres;
            document.getElementById('apellidos').value = d.apellidos;
            estado.textContent = 'Datos completados desde RENIEC.';
          } else {
            estado.textContent = d.mensaje;
          }
        })
        .catch(function () { estado.textContent = 'No se pudo consultar RENIEC.'; })
        .finally(function () { botonReniec.disabled = false; });
    });
  }

  var menuLateral = document.querySelector('.lateral .menu');
  var deslizador = menuLateral && menuLateral.querySelector('.deslizador');
  var escritorio = window.matchMedia('(min-width: 861px)');
  function moverDeslizador(enlace) {
    if (!deslizador || !enlace || !escritorio.matches) { return; }
    deslizador.style.height = enlace.offsetHeight + 'px';
    deslizador.style.transform = 'translateY(' + enlace.offsetTop + 'px)';
    deslizador.style.opacity = '1';
  }
  if (deslizador) {
    var activoMenu = menuLateral.querySelector('a.activo');
    if (activoMenu) {
      menuLateral.classList.add('con-deslizador');
      moverDeslizador(activoMenu);
      requestAnimationFrame(function () { requestAnimationFrame(function () { deslizador.classList.add('listo'); }); });
    }
    window.addEventListener('resize', function () { moverDeslizador(menuLateral.querySelector('a.activo')); });
    menuLateral.querySelectorAll('a').forEach(function (enlace) {
      enlace.addEventListener('click', function (e) {
        if (!escritorio.matches || e.ctrlKey || e.metaKey || e.shiftKey || e.button !== 0 || enlace.classList.contains('activo')) { return; }
        e.preventDefault();
        menuLateral.classList.add('con-deslizador');
        deslizador.classList.add('listo');
        menuLateral.querySelectorAll('a.activo').forEach(function (x) { x.classList.remove('activo'); });
        enlace.classList.add('activo');
        moverDeslizador(enlace);
        setTimeout(function () { window.location.href = enlace.href; }, 230);
      });
    });
  }
  var botonFijar = document.querySelector('[data-fijar-lateral]');
  if (botonFijar) {
    var raiz = document.documentElement;
    botonFijar.setAttribute('aria-pressed', raiz.classList.contains('lateral-fija') ? 'true' : 'false');
    botonFijar.addEventListener('click', function () {
      var fija = raiz.classList.toggle('lateral-fija');
      botonFijar.setAttribute('aria-pressed', fija ? 'true' : 'false');
      botonFijar.title = fija ? 'Contraer menú' : 'Mantener menú abierto';
      try { localStorage.setItem('fb-lateral', fija ? 'fija' : 'auto'); } catch (err) { }
      if (!fija) { botonFijar.blur(); }
    });
  }

  var cuerpo = document.body;
  function alternarMenu(abrir) {
    cuerpo.classList.toggle('menu-abierto', abrir);
    document.querySelectorAll('[data-abrir-menu]').forEach(function (b) { b.setAttribute('aria-expanded', abrir ? 'true' : 'false'); });
  }
  document.querySelectorAll('[data-abrir-menu]').forEach(function (b) {
    b.addEventListener('click', function () { alternarMenu(true); });
  });
  document.querySelectorAll('[data-cerrar-menu]').forEach(function (b) {
    b.addEventListener('click', function () { alternarMenu(false); });
  });
  document.querySelectorAll('.cajon .menu a').forEach(function (a) {
    a.addEventListener('click', function () { alternarMenu(false); });
  });
  document.addEventListener('keydown', function (e) {
    if (e.key === 'Escape' && cuerpo.classList.contains('menu-abierto')) { alternarMenu(false); }
  });

  document.querySelectorAll('table.tabla').forEach(function (tabla) {
    var cabeceras = tabla.querySelectorAll('thead th');
    if (!cabeceras.length || tabla.classList.contains('compacta') || tabla.classList.contains('comparacion')) { return; }
    var nombres = Array.prototype.map.call(cabeceras, function (th) { return th.textContent.trim(); });
    tabla.querySelectorAll('tbody tr').forEach(function (fila) {
      Array.prototype.forEach.call(fila.children, function (celda, i) {
        if (celda.colSpan > 1) { return; }
        celda.dataset.label = nombres[i] || '';
        var valor = document.createElement('div');
        valor.className = 'celda-valor';
        while (celda.firstChild) { valor.appendChild(celda.firstChild); }
        celda.appendChild(valor);
      });
    });
    tabla.classList.add('tarjetas-movil');
    var caja = tabla.closest('.tabla-caja');
    if (caja) { caja.classList.add('caja-tarjetas'); }
  });

  document.querySelectorAll('[data-grupo-permisos]').forEach(function (grupo) {
    var casillas = grupo.querySelectorAll('input[type=checkbox][name=permisos]');
    var contador = grupo.querySelector('[data-contador]');
    var boton = grupo.querySelector('[data-marcar-grupo]');
    function actualizar() {
      var marcadas = Array.prototype.filter.call(casillas, function (c) { return c.checked; }).length;
      contador.textContent = marcadas + '/' + casillas.length;
      boton.textContent = marcadas === casillas.length ? 'Quitar todo' : 'Marcar todo';
    }
    casillas.forEach(function (c) { c.addEventListener('change', actualizar); });
    boton.addEventListener('click', function () {
      var marcar = Array.prototype.some.call(casillas, function (c) { return !c.checked; });
      casillas.forEach(function (c) { if (!c.disabled) { c.checked = marcar; } });
      actualizar();
    });
    actualizar();
  });

  document.querySelectorAll('input[inputmode=numeric], input#destino, input#cuenta').forEach(function (input) {
    // El número de cuenta lleva guion: 001-0000001
    var sobra = input.inputMode === 'numeric' ? /\D/g : /[^\d-]/g;
    input.addEventListener('input', function () {
      var limpio = input.value.replace(sobra, '');
      if (limpio === input.value) { return; }
      var cursor = input.value.slice(0, input.selectionStart).replace(sobra, '').length;
      input.value = limpio;
      input.setSelectionRange(cursor, cursor);
    });
  });

  document.querySelectorAll('form[data-recibos]').forEach(function (form) {
    var casillas = Array.prototype.slice.call(form.querySelectorAll('input[name=recibos]'));
    var total = form.querySelector('[data-total]');
    var campo = form.querySelector('[data-total-campo]');
    var boton = form.querySelector('[data-pagar]');
    function recalcular() {
      var suma = casillas.reduce(function (acc, c) { return c.checked ? acc + Number(c.dataset.monto) : acc; }, 0);
      var texto = suma.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 });
      total.textContent = texto;
      campo.value = texto;
      boton.disabled = suma === 0;
    }
    casillas.forEach(function (c, i) {
      c.addEventListener('change', function () {
        casillas.forEach(function (otra, j) {
          if (c.checked && j < i) { otra.checked = true; }
          if (!c.checked && j > i) { otra.checked = false; }
        });
        recalcular();
      });
    });
    recalcular();
  });
})();

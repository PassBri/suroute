/* =====================================================================================
 * Álbum de SuRoute: el mismo motor para la web, Android (WebView) e iPhone (WKWebView).
 * Arma las páginas de 21 × 21 cm con ocho diseños (ANTIGUO, BLANCO, PASTEL, EXPEDICION y los de temporada: NAVIDAD, GRADO, BEBE, SANTANDER):
 *   portada · apertura del año · los recuerdos (plantillas según cuántas fotos haya) · cada viaje
 *   como una Expedición (la ruta de sus campamentos y sus datos, como el «Travel Book» de Polarsteps)
 *   · la carta de cierre · la contraportada.
 * Modos: "revista" (vista previa pasando páginas a doble hoja) e "imprimir" (una página por hoja, para el PDF).
 * datos = { diseno, titulo, subtitulo, frase, carta, firma, idioma, tx:{…textos…},
 *           recuerdos:[{ id, fecha:"aaaa-mm-dd", fin?, ocasion?, titulo?, nota?, lugar?, viaje?, fotos:[{ src, w, h }] }] }
 * ===================================================================================== */
(function (raiz) {
  "use strict";
  var DISENOS = ["ANTIGUO", "BLANCO", "PASTEL", "EXPEDICION", "NAVIDAD", "GRADO", "BEBE", "SANTANDER"];
  // Un solo formato, 21 × 28 cm. Los álbumes que se guardaron cuadrados también salen verticales
  var FORMATOS = { VERTICAL: { ancho: 210, alto: 280 } };
  function formato() { return "VERTICAL"; }
  var PPP_MIN = 200; // por debajo de 200 puntos por pulgada la foto impresa ya se ve suave
  function esc(s) { return String(s == null ? "" : s).replace(/[&<>"']/g, function (c) { return { "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]; }); }
  function txt(d, k, def) { return (d.tx && d.tx[k]) || def; }
  function fecha(d, iso, conAnio) {
    if (!iso) return "";
    var p = iso.split("-"), f = new Date(+p[0], +p[1] - 1, +p[2] || 1);
    try { return f.toLocaleDateString(d.idioma || "es", conAnio ? { day: "numeric", month: "long", year: "numeric" } : { day: "numeric", month: "long" }); } catch (e) { return iso; }
  }
  function rango(d, r) { return r.fin && r.fin !== r.fecha ? fecha(d, r.fecha) + " – " + fecha(d, r.fin) : fecha(d, r.fecha); }
  function ocasion(d, r) { return r.ocasion && d.tx && d.tx.ocasiones ? d.tx.ocasiones[r.ocasion] || "" : ""; }
  function pie(d, r) { return [r.titulo || ocasion(d, r), rango(d, r), r.lugar].filter(Boolean).map(esc).join(" · "); }
  function dias(a, b) { var x = new Date(a), y = new Date(b || a); return Math.max(1, Math.round((y - x) / 864e5) + 1); }

  /* ---------- Las piezas de cada página ---------- */
  var MARCA = '<svg class="marca-sr" viewBox="0 0 100 100" aria-hidden="true"><path d="M41.45 85.53A38 38 0 1 1 58.55 85.53" fill="none" stroke="var(--lacre)" stroke-width="2.7"/><circle cx="50" cy="86.50" r="3.7" fill="var(--lacre)"/></svg>';
  var MONTANA = '<svg class="medallon" viewBox="0 0 200 200" aria-hidden="true"><defs><clipPath id="albclip"><circle cx="100" cy="96" r="70"/></clipPath></defs><circle cx="100" cy="96" r="70" fill="var(--hoja-clara)"/><g clip-path="url(#albclip)"><path d="M26 140 L72 84 L90 104 L118 66 L176 140 L176 200 L26 200Z" fill="var(--monte)"/><path d="M110 77 L118 66 L126 78 Z" fill="var(--hoja-clara)"/><circle cx="142" cy="70" r="9" fill="var(--sol)"/><rect x="0" y="140" width="200" height="60" fill="var(--hoja-clara)" opacity=".55"/></g><path d="M82.9 171.06 A76 76 0 1 1 117.1 171.06" fill="none" stroke="var(--lacre)" stroke-width="2.4"/><circle cx="100" cy="173" r="5.2" fill="var(--lacre)"/></svg>';
  /* La edición de cada foto (la misma en la web, Android e iPhone): fl, el filtro; br, ct, sa y ca, brillo, contraste,
     saturación y calidez (−50 a 50); z, el acercamiento (100 a 300 %); vo, volteada. Todo con CSS: la foto original no cambia. */
  var FILTROS = { pelicula: "contrast(1.06) saturate(.82) sepia(.14) brightness(1.02)", byn: "grayscale(1) contrast(1.12)", calido: "sepia(.22) saturate(1.12) brightness(1.02)",
    fresco: "saturate(.9) hue-rotate(-10deg) brightness(1.04)", suave: "contrast(.88) brightness(1.07) saturate(.88)", vivo: "saturate(1.3) contrast(1.08)",
    sepia: "sepia(.75) contrast(.95) brightness(1.02)", noche: "grayscale(.35) contrast(1.15) brightness(.92)" };
  function num(v, a, b, d) { v = +v; return isFinite(v) && v !== null ? Math.max(a, Math.min(b, v)) : d; }
  function filtroFoto(f) {
    var x = [], br = num(f.br, -50, 50, 0), ct = num(f.ct, -50, 50, 0), sa = num(f.sa, -50, 50, 0), ca = num(f.ca, -50, 50, 0);
    if (f.fl && FILTROS[f.fl]) x.push(FILTROS[f.fl]);
    if (br) x.push("brightness(" + (1 + br / 100) + ")");
    if (ct) x.push("contrast(" + (1 + ct / 100) + ")");
    if (sa) x.push("saturate(" + (1 + sa / 100) + ")");
    if (ca > 0) x.push("sepia(" + (ca / 160) + ") saturate(" + (1 + ca / 300) + ")");
    if (ca < 0) x.push("hue-rotate(" + (ca / 4) + "deg) saturate(" + (1 + ca / 400) + ")");
    return x.join(" ");
  }
  function estiloFoto(f) {
    var fx = num(f.fx, 0, 100, 50), fy = num(f.fy, 0, 100, 50), z = num(f.z, 100, 300, 100), e = [];
    if (f.fx != null || f.fy != null) e.push("object-position:" + fx + "% " + fy + "%");
    // Acercar alrededor del punto importante; voltear alrededor del centro (después de voltear, el punto queda en 100 − fx)
    if (f.vo) e.push("transform-origin:0 0;transform:translate(" + (100 - fx) + "%," + fy + "%) scale(" + z / 100 + ") translate(" + (fx - 100) + "%," + (-fy) + "%) translate(50%,0) scaleX(-1) translate(-50%,0)");
    else if (z > 100) e.push("transform:scale(" + z / 100 + ");transform-origin:" + fx + "% " + fy + "%");
    var fl = filtroFoto(f); if (fl) e.push("filter:" + fl);
    return e.join(";");
  }
  function foto(f, clase) {
    if (!f) return "";
    // El encuadre: el punto que la persona eligió (fx, fy en %) queda a la vista cuando la foto se recorta; y su edición
    var st = estiloFoto(f);
    return '<div class="ft ' + (clase || "") + '"><img src="' + esc(f.src) + '" alt="" decoding="sync"' + (st ? ' style="' + st + '"' : "") + "></div>";
  }
  function pag(tipo, cuerpo, extra) { return { tipo: tipo, html: '<section class="pg pg-' + tipo + (extra ? " " + extra : "") + '">' + cuerpo + "</section>" }; }
  /** La ficha de un recuerdo, como una entrada de bitácora: el título manda; fecha y lugar en voz baja; la nota para leer */
  function ficha(d, r, conNota, clase) {
    var t = r.titulo || ocasion(d, r) || fecha(d, r.fecha, true);
    var meta = [r.titulo || ocasion(d, r) ? rango(d, r) : "", r.lugar].filter(Boolean).map(esc).join(", ");
    return '<div class="ficha' + (clase ? " " + clase : "") + '"><h3 class="tit">' + esc(t) + "</h3>" + (meta ? '<p class="meta">' + meta + "</p>" : "") + (conNota ? nota(r) : "") + "</div>";
  }
  /** Lo breve va con la letra del cuaderno; lo largo, con la de libro, para que quepa y se lea bien. */
  function aMano(t) { return String(t).length <= 150 ? " mano" : ""; }
  function nota(r) { return r.nota ? '<p class="nota' + aMano(r.nota) + '">' + esc(r.nota) + "</p>" : ""; }

  /* ---------- Plantillas de recuerdo ---------- */
  /* ---------- QR: un código en la página que lleva al video o al audio de ese recuerdo ----------
   * Generador de QR: qrcode-generator 1.4.4, de Kazuhiko Arase (licencia MIT, https://github.com/kazuhikoarase/qrcode-generator). */
  var qrcode = function() {
  
    //---------------------------------------------------------------------
    // qrcode
    //---------------------------------------------------------------------
  
    /**
     * qrcode
     * @param typeNumber 1 to 40
     * @param errorCorrectionLevel 'L','M','Q','H'
     */
    var qrcode = function(typeNumber, errorCorrectionLevel) {
  
      var PAD0 = 0xEC;
      var PAD1 = 0x11;
  
      var _typeNumber = typeNumber;
      var _errorCorrectionLevel = QRErrorCorrectionLevel[errorCorrectionLevel];
      var _modules = null;
      var _moduleCount = 0;
      var _dataCache = null;
      var _dataList = [];
  
      var _this = {};
  
      var makeImpl = function(test, maskPattern) {
  
        _moduleCount = _typeNumber * 4 + 17;
        _modules = function(moduleCount) {
          var modules = new Array(moduleCount);
          for (var row = 0; row < moduleCount; row += 1) {
            modules[row] = new Array(moduleCount);
            for (var col = 0; col < moduleCount; col += 1) {
              modules[row][col] = null;
            }
          }
          return modules;
        }(_moduleCount);
  
        setupPositionProbePattern(0, 0);
        setupPositionProbePattern(_moduleCount - 7, 0);
        setupPositionProbePattern(0, _moduleCount - 7);
        setupPositionAdjustPattern();
        setupTimingPattern();
        setupTypeInfo(test, maskPattern);
  
        if (_typeNumber >= 7) {
          setupTypeNumber(test);
        }
  
        if (_dataCache == null) {
          _dataCache = createData(_typeNumber, _errorCorrectionLevel, _dataList);
        }
  
        mapData(_dataCache, maskPattern);
      };
  
      var setupPositionProbePattern = function(row, col) {
  
        for (var r = -1; r <= 7; r += 1) {
  
          if (row + r <= -1 || _moduleCount <= row + r) continue;
  
          for (var c = -1; c <= 7; c += 1) {
  
            if (col + c <= -1 || _moduleCount <= col + c) continue;
  
            if ( (0 <= r && r <= 6 && (c == 0 || c == 6) )
                || (0 <= c && c <= 6 && (r == 0 || r == 6) )
                || (2 <= r && r <= 4 && 2 <= c && c <= 4) ) {
              _modules[row + r][col + c] = true;
            } else {
              _modules[row + r][col + c] = false;
            }
          }
        }
      };
  
      var getBestMaskPattern = function() {
  
        var minLostPoint = 0;
        var pattern = 0;
  
        for (var i = 0; i < 8; i += 1) {
  
          makeImpl(true, i);
  
          var lostPoint = QRUtil.getLostPoint(_this);
  
          if (i == 0 || minLostPoint > lostPoint) {
            minLostPoint = lostPoint;
            pattern = i;
          }
        }
  
        return pattern;
      };
  
      var setupTimingPattern = function() {
  
        for (var r = 8; r < _moduleCount - 8; r += 1) {
          if (_modules[r][6] != null) {
            continue;
          }
          _modules[r][6] = (r % 2 == 0);
        }
  
        for (var c = 8; c < _moduleCount - 8; c += 1) {
          if (_modules[6][c] != null) {
            continue;
          }
          _modules[6][c] = (c % 2 == 0);
        }
      };
  
      var setupPositionAdjustPattern = function() {
  
        var pos = QRUtil.getPatternPosition(_typeNumber);
  
        for (var i = 0; i < pos.length; i += 1) {
  
          for (var j = 0; j < pos.length; j += 1) {
  
            var row = pos[i];
            var col = pos[j];
  
            if (_modules[row][col] != null) {
              continue;
            }
  
            for (var r = -2; r <= 2; r += 1) {
  
              for (var c = -2; c <= 2; c += 1) {
  
                if (r == -2 || r == 2 || c == -2 || c == 2
                    || (r == 0 && c == 0) ) {
                  _modules[row + r][col + c] = true;
                } else {
                  _modules[row + r][col + c] = false;
                }
              }
            }
          }
        }
      };
  
      var setupTypeNumber = function(test) {
  
        var bits = QRUtil.getBCHTypeNumber(_typeNumber);
  
        for (var i = 0; i < 18; i += 1) {
          var mod = (!test && ( (bits >> i) & 1) == 1);
          _modules[Math.floor(i / 3)][i % 3 + _moduleCount - 8 - 3] = mod;
        }
  
        for (var i = 0; i < 18; i += 1) {
          var mod = (!test && ( (bits >> i) & 1) == 1);
          _modules[i % 3 + _moduleCount - 8 - 3][Math.floor(i / 3)] = mod;
        }
      };
  
      var setupTypeInfo = function(test, maskPattern) {
  
        var data = (_errorCorrectionLevel << 3) | maskPattern;
        var bits = QRUtil.getBCHTypeInfo(data);
  
        // vertical
        for (var i = 0; i < 15; i += 1) {
  
          var mod = (!test && ( (bits >> i) & 1) == 1);
  
          if (i < 6) {
            _modules[i][8] = mod;
          } else if (i < 8) {
            _modules[i + 1][8] = mod;
          } else {
            _modules[_moduleCount - 15 + i][8] = mod;
          }
        }
  
        // horizontal
        for (var i = 0; i < 15; i += 1) {
  
          var mod = (!test && ( (bits >> i) & 1) == 1);
  
          if (i < 8) {
            _modules[8][_moduleCount - i - 1] = mod;
          } else if (i < 9) {
            _modules[8][15 - i - 1 + 1] = mod;
          } else {
            _modules[8][15 - i - 1] = mod;
          }
        }
  
        // fixed module
        _modules[_moduleCount - 8][8] = (!test);
      };
  
      var mapData = function(data, maskPattern) {
  
        var inc = -1;
        var row = _moduleCount - 1;
        var bitIndex = 7;
        var byteIndex = 0;
        var maskFunc = QRUtil.getMaskFunction(maskPattern);
  
        for (var col = _moduleCount - 1; col > 0; col -= 2) {
  
          if (col == 6) col -= 1;
  
          while (true) {
  
            for (var c = 0; c < 2; c += 1) {
  
              if (_modules[row][col - c] == null) {
  
                var dark = false;
  
                if (byteIndex < data.length) {
                  dark = ( ( (data[byteIndex] >>> bitIndex) & 1) == 1);
                }
  
                var mask = maskFunc(row, col - c);
  
                if (mask) {
                  dark = !dark;
                }
  
                _modules[row][col - c] = dark;
                bitIndex -= 1;
  
                if (bitIndex == -1) {
                  byteIndex += 1;
                  bitIndex = 7;
                }
              }
            }
  
            row += inc;
  
            if (row < 0 || _moduleCount <= row) {
              row -= inc;
              inc = -inc;
              break;
            }
          }
        }
      };
  
      var createBytes = function(buffer, rsBlocks) {
  
        var offset = 0;
  
        var maxDcCount = 0;
        var maxEcCount = 0;
  
        var dcdata = new Array(rsBlocks.length);
        var ecdata = new Array(rsBlocks.length);
  
        for (var r = 0; r < rsBlocks.length; r += 1) {
  
          var dcCount = rsBlocks[r].dataCount;
          var ecCount = rsBlocks[r].totalCount - dcCount;
  
          maxDcCount = Math.max(maxDcCount, dcCount);
          maxEcCount = Math.max(maxEcCount, ecCount);
  
          dcdata[r] = new Array(dcCount);
  
          for (var i = 0; i < dcdata[r].length; i += 1) {
            dcdata[r][i] = 0xff & buffer.getBuffer()[i + offset];
          }
          offset += dcCount;
  
          var rsPoly = QRUtil.getErrorCorrectPolynomial(ecCount);
          var rawPoly = qrPolynomial(dcdata[r], rsPoly.getLength() - 1);
  
          var modPoly = rawPoly.mod(rsPoly);
          ecdata[r] = new Array(rsPoly.getLength() - 1);
          for (var i = 0; i < ecdata[r].length; i += 1) {
            var modIndex = i + modPoly.getLength() - ecdata[r].length;
            ecdata[r][i] = (modIndex >= 0)? modPoly.getAt(modIndex) : 0;
          }
        }
  
        var totalCodeCount = 0;
        for (var i = 0; i < rsBlocks.length; i += 1) {
          totalCodeCount += rsBlocks[i].totalCount;
        }
  
        var data = new Array(totalCodeCount);
        var index = 0;
  
        for (var i = 0; i < maxDcCount; i += 1) {
          for (var r = 0; r < rsBlocks.length; r += 1) {
            if (i < dcdata[r].length) {
              data[index] = dcdata[r][i];
              index += 1;
            }
          }
        }
  
        for (var i = 0; i < maxEcCount; i += 1) {
          for (var r = 0; r < rsBlocks.length; r += 1) {
            if (i < ecdata[r].length) {
              data[index] = ecdata[r][i];
              index += 1;
            }
          }
        }
  
        return data;
      };
  
      var createData = function(typeNumber, errorCorrectionLevel, dataList) {
  
        var rsBlocks = QRRSBlock.getRSBlocks(typeNumber, errorCorrectionLevel);
  
        var buffer = qrBitBuffer();
  
        for (var i = 0; i < dataList.length; i += 1) {
          var data = dataList[i];
          buffer.put(data.getMode(), 4);
          buffer.put(data.getLength(), QRUtil.getLengthInBits(data.getMode(), typeNumber) );
          data.write(buffer);
        }
  
        // calc num max data.
        var totalDataCount = 0;
        for (var i = 0; i < rsBlocks.length; i += 1) {
          totalDataCount += rsBlocks[i].dataCount;
        }
  
        if (buffer.getLengthInBits() > totalDataCount * 8) {
          throw 'code length overflow. ('
            + buffer.getLengthInBits()
            + '>'
            + totalDataCount * 8
            + ')';
        }
  
        // end code
        if (buffer.getLengthInBits() + 4 <= totalDataCount * 8) {
          buffer.put(0, 4);
        }
  
        // padding
        while (buffer.getLengthInBits() % 8 != 0) {
          buffer.putBit(false);
        }
  
        // padding
        while (true) {
  
          if (buffer.getLengthInBits() >= totalDataCount * 8) {
            break;
          }
          buffer.put(PAD0, 8);
  
          if (buffer.getLengthInBits() >= totalDataCount * 8) {
            break;
          }
          buffer.put(PAD1, 8);
        }
  
        return createBytes(buffer, rsBlocks);
      };
  
      _this.addData = function(data, mode) {
  
        mode = mode || 'Byte';
  
        var newData = null;
  
        switch(mode) {
        case 'Numeric' :
          newData = qrNumber(data);
          break;
        case 'Alphanumeric' :
          newData = qrAlphaNum(data);
          break;
        case 'Byte' :
          newData = qr8BitByte(data);
          break;
        case 'Kanji' :
          newData = qrKanji(data);
          break;
        default :
          throw 'mode:' + mode;
        }
  
        _dataList.push(newData);
        _dataCache = null;
      };
  
      _this.isDark = function(row, col) {
        if (row < 0 || _moduleCount <= row || col < 0 || _moduleCount <= col) {
          throw row + ',' + col;
        }
        return _modules[row][col];
      };
  
      _this.getModuleCount = function() {
        return _moduleCount;
      };
  
      _this.make = function() {
        if (_typeNumber < 1) {
          var typeNumber = 1;
  
          for (; typeNumber < 40; typeNumber++) {
            var rsBlocks = QRRSBlock.getRSBlocks(typeNumber, _errorCorrectionLevel);
            var buffer = qrBitBuffer();
  
            for (var i = 0; i < _dataList.length; i++) {
              var data = _dataList[i];
              buffer.put(data.getMode(), 4);
              buffer.put(data.getLength(), QRUtil.getLengthInBits(data.getMode(), typeNumber) );
              data.write(buffer);
            }
  
            var totalDataCount = 0;
            for (var i = 0; i < rsBlocks.length; i++) {
              totalDataCount += rsBlocks[i].dataCount;
            }
  
            if (buffer.getLengthInBits() <= totalDataCount * 8) {
              break;
            }
          }
  
          _typeNumber = typeNumber;
        }
  
        makeImpl(false, getBestMaskPattern() );
      };
  
      _this.createTableTag = function(cellSize, margin) {
  
        cellSize = cellSize || 2;
        margin = (typeof margin == 'undefined')? cellSize * 4 : margin;
  
        var qrHtml = '';
  
        qrHtml += '<table style="';
        qrHtml += ' border-width: 0px; border-style: none;';
        qrHtml += ' border-collapse: collapse;';
        qrHtml += ' padding: 0px; margin: ' + margin + 'px;';
        qrHtml += '">';
        qrHtml += '<tbody>';
  
        for (var r = 0; r < _this.getModuleCount(); r += 1) {
  
          qrHtml += '<tr>';
  
          for (var c = 0; c < _this.getModuleCount(); c += 1) {
            qrHtml += '<td style="';
            qrHtml += ' border-width: 0px; border-style: none;';
            qrHtml += ' border-collapse: collapse;';
            qrHtml += ' padding: 0px; margin: 0px;';
            qrHtml += ' width: ' + cellSize + 'px;';
            qrHtml += ' height: ' + cellSize + 'px;';
            qrHtml += ' background-color: ';
            qrHtml += _this.isDark(r, c)? '#000000' : '#ffffff';
            qrHtml += ';';
            qrHtml += '"/>';
          }
  
          qrHtml += '</tr>';
        }
  
        qrHtml += '</tbody>';
        qrHtml += '</table>';
  
        return qrHtml;
      };
  
      _this.createSvgTag = function(cellSize, margin, alt, title) {
  
        var opts = {};
        if (typeof arguments[0] == 'object') {
          // Called by options.
          opts = arguments[0];
          // overwrite cellSize and margin.
          cellSize = opts.cellSize;
          margin = opts.margin;
          alt = opts.alt;
          title = opts.title;
        }
  
        cellSize = cellSize || 2;
        margin = (typeof margin == 'undefined')? cellSize * 4 : margin;
  
        // Compose alt property surrogate
        alt = (typeof alt === 'string') ? {text: alt} : alt || {};
        alt.text = alt.text || null;
        alt.id = (alt.text) ? alt.id || 'qrcode-description' : null;
  
        // Compose title property surrogate
        title = (typeof title === 'string') ? {text: title} : title || {};
        title.text = title.text || null;
        title.id = (title.text) ? title.id || 'qrcode-title' : null;
  
        var size = _this.getModuleCount() * cellSize + margin * 2;
        var c, mc, r, mr, qrSvg='', rect;
  
        rect = 'l' + cellSize + ',0 0,' + cellSize +
          ' -' + cellSize + ',0 0,-' + cellSize + 'z ';
  
        qrSvg += '<svg version="1.1" xmlns="http://www.w3.org/2000/svg"';
        qrSvg += !opts.scalable ? ' width="' + size + 'px" height="' + size + 'px"' : '';
        qrSvg += ' viewBox="0 0 ' + size + ' ' + size + '" ';
        qrSvg += ' preserveAspectRatio="xMinYMin meet"';
        qrSvg += (title.text || alt.text) ? ' role="img" aria-labelledby="' +
            escapeXml([title.id, alt.id].join(' ').trim() ) + '"' : '';
        qrSvg += '>';
        qrSvg += (title.text) ? '<title id="' + escapeXml(title.id) + '">' +
            escapeXml(title.text) + '</title>' : '';
        qrSvg += (alt.text) ? '<description id="' + escapeXml(alt.id) + '">' +
            escapeXml(alt.text) + '</description>' : '';
        qrSvg += '<rect width="100%" height="100%" fill="white" cx="0" cy="0"/>';
        qrSvg += '<path d="';
  
        for (r = 0; r < _this.getModuleCount(); r += 1) {
          mr = r * cellSize + margin;
          for (c = 0; c < _this.getModuleCount(); c += 1) {
            if (_this.isDark(r, c) ) {
              mc = c*cellSize+margin;
              qrSvg += 'M' + mc + ',' + mr + rect;
            }
          }
        }
  
        qrSvg += '" stroke="transparent" fill="black"/>';
        qrSvg += '</svg>';
  
        return qrSvg;
      };
  
      _this.createDataURL = function(cellSize, margin) {
  
        cellSize = cellSize || 2;
        margin = (typeof margin == 'undefined')? cellSize * 4 : margin;
  
        var size = _this.getModuleCount() * cellSize + margin * 2;
        var min = margin;
        var max = size - margin;
  
        return createDataURL(size, size, function(x, y) {
          if (min <= x && x < max && min <= y && y < max) {
            var c = Math.floor( (x - min) / cellSize);
            var r = Math.floor( (y - min) / cellSize);
            return _this.isDark(r, c)? 0 : 1;
          } else {
            return 1;
          }
        } );
      };
  
      _this.createImgTag = function(cellSize, margin, alt) {
  
        cellSize = cellSize || 2;
        margin = (typeof margin == 'undefined')? cellSize * 4 : margin;
  
        var size = _this.getModuleCount() * cellSize + margin * 2;
  
        var img = '';
        img += '<img';
        img += '\u0020src="';
        img += _this.createDataURL(cellSize, margin);
        img += '"';
        img += '\u0020width="';
        img += size;
        img += '"';
        img += '\u0020height="';
        img += size;
        img += '"';
        if (alt) {
          img += '\u0020alt="';
          img += escapeXml(alt);
          img += '"';
        }
        img += '/>';
  
        return img;
      };
  
      var escapeXml = function(s) {
        var escaped = '';
        for (var i = 0; i < s.length; i += 1) {
          var c = s.charAt(i);
          switch(c) {
          case '<': escaped += '&lt;'; break;
          case '>': escaped += '&gt;'; break;
          case '&': escaped += '&amp;'; break;
          case '"': escaped += '&quot;'; break;
          default : escaped += c; break;
          }
        }
        return escaped;
      };
  
      var _createHalfASCII = function(margin) {
        var cellSize = 1;
        margin = (typeof margin == 'undefined')? cellSize * 2 : margin;
  
        var size = _this.getModuleCount() * cellSize + margin * 2;
        var min = margin;
        var max = size - margin;
  
        var y, x, r1, r2, p;
  
        var blocks = {
          '██': '█',
          '█ ': '▀',
          ' █': '▄',
          '  ': ' '
        };
  
        var blocksLastLineNoMargin = {
          '██': '▀',
          '█ ': '▀',
          ' █': ' ',
          '  ': ' '
        };
  
        var ascii = '';
        for (y = 0; y < size; y += 2) {
          r1 = Math.floor((y - min) / cellSize);
          r2 = Math.floor((y + 1 - min) / cellSize);
          for (x = 0; x < size; x += 1) {
            p = '█';
  
            if (min <= x && x < max && min <= y && y < max && _this.isDark(r1, Math.floor((x - min) / cellSize))) {
              p = ' ';
            }
  
            if (min <= x && x < max && min <= y+1 && y+1 < max && _this.isDark(r2, Math.floor((x - min) / cellSize))) {
              p += ' ';
            }
            else {
              p += '█';
            }
  
            // Output 2 characters per pixel, to create full square. 1 character per pixels gives only half width of square.
            ascii += (margin < 1 && y+1 >= max) ? blocksLastLineNoMargin[p] : blocks[p];
          }
  
          ascii += '\n';
        }
  
        if (size % 2 && margin > 0) {
          return ascii.substring(0, ascii.length - size - 1) + Array(size+1).join('▀');
        }
  
        return ascii.substring(0, ascii.length-1);
      };
  
      _this.createASCII = function(cellSize, margin) {
        cellSize = cellSize || 1;
  
        if (cellSize < 2) {
          return _createHalfASCII(margin);
        }
  
        cellSize -= 1;
        margin = (typeof margin == 'undefined')? cellSize * 2 : margin;
  
        var size = _this.getModuleCount() * cellSize + margin * 2;
        var min = margin;
        var max = size - margin;
  
        var y, x, r, p;
  
        var white = Array(cellSize+1).join('██');
        var black = Array(cellSize+1).join('  ');
  
        var ascii = '';
        var line = '';
        for (y = 0; y < size; y += 1) {
          r = Math.floor( (y - min) / cellSize);
          line = '';
          for (x = 0; x < size; x += 1) {
            p = 1;
  
            if (min <= x && x < max && min <= y && y < max && _this.isDark(r, Math.floor((x - min) / cellSize))) {
              p = 0;
            }
  
            // Output 2 characters per pixel, to create full square. 1 character per pixels gives only half width of square.
            line += p ? white : black;
          }
  
          for (r = 0; r < cellSize; r += 1) {
            ascii += line + '\n';
          }
        }
  
        return ascii.substring(0, ascii.length-1);
      };
  
      _this.renderTo2dContext = function(context, cellSize) {
        cellSize = cellSize || 2;
        var length = _this.getModuleCount();
        for (var row = 0; row < length; row++) {
          for (var col = 0; col < length; col++) {
            context.fillStyle = _this.isDark(row, col) ? 'black' : 'white';
            context.fillRect(row * cellSize, col * cellSize, cellSize, cellSize);
          }
        }
      }
  
      return _this;
    };
  
    //---------------------------------------------------------------------
    // qrcode.stringToBytes
    //---------------------------------------------------------------------
  
    qrcode.stringToBytesFuncs = {
      'default' : function(s) {
        var bytes = [];
        for (var i = 0; i < s.length; i += 1) {
          var c = s.charCodeAt(i);
          bytes.push(c & 0xff);
        }
        return bytes;
      }
    };
  
    qrcode.stringToBytes = qrcode.stringToBytesFuncs['default'];
  
    //---------------------------------------------------------------------
    // qrcode.createStringToBytes
    //---------------------------------------------------------------------
  
    /**
     * @param unicodeData base64 string of byte array.
     * [16bit Unicode],[16bit Bytes], ...
     * @param numChars
     */
    qrcode.createStringToBytes = function(unicodeData, numChars) {
  
      // create conversion map.
  
      var unicodeMap = function() {
  
        var bin = base64DecodeInputStream(unicodeData);
        var read = function() {
          var b = bin.read();
          if (b == -1) throw 'eof';
          return b;
        };
  
        var count = 0;
        var unicodeMap = {};
        while (true) {
          var b0 = bin.read();
          if (b0 == -1) break;
          var b1 = read();
          var b2 = read();
          var b3 = read();
          var k = String.fromCharCode( (b0 << 8) | b1);
          var v = (b2 << 8) | b3;
          unicodeMap[k] = v;
          count += 1;
        }
        if (count != numChars) {
          throw count + ' != ' + numChars;
        }
  
        return unicodeMap;
      }();
  
      var unknownChar = '?'.charCodeAt(0);
  
      return function(s) {
        var bytes = [];
        for (var i = 0; i < s.length; i += 1) {
          var c = s.charCodeAt(i);
          if (c < 128) {
            bytes.push(c);
          } else {
            var b = unicodeMap[s.charAt(i)];
            if (typeof b == 'number') {
              if ( (b & 0xff) == b) {
                // 1byte
                bytes.push(b);
              } else {
                // 2bytes
                bytes.push(b >>> 8);
                bytes.push(b & 0xff);
              }
            } else {
              bytes.push(unknownChar);
            }
          }
        }
        return bytes;
      };
    };
  
    //---------------------------------------------------------------------
    // QRMode
    //---------------------------------------------------------------------
  
    var QRMode = {
      MODE_NUMBER :    1 << 0,
      MODE_ALPHA_NUM : 1 << 1,
      MODE_8BIT_BYTE : 1 << 2,
      MODE_KANJI :     1 << 3
    };
  
    //---------------------------------------------------------------------
    // QRErrorCorrectionLevel
    //---------------------------------------------------------------------
  
    var QRErrorCorrectionLevel = {
      L : 1,
      M : 0,
      Q : 3,
      H : 2
    };
  
    //---------------------------------------------------------------------
    // QRMaskPattern
    //---------------------------------------------------------------------
  
    var QRMaskPattern = {
      PATTERN000 : 0,
      PATTERN001 : 1,
      PATTERN010 : 2,
      PATTERN011 : 3,
      PATTERN100 : 4,
      PATTERN101 : 5,
      PATTERN110 : 6,
      PATTERN111 : 7
    };
  
    //---------------------------------------------------------------------
    // QRUtil
    //---------------------------------------------------------------------
  
    var QRUtil = function() {
  
      var PATTERN_POSITION_TABLE = [
        [],
        [6, 18],
        [6, 22],
        [6, 26],
        [6, 30],
        [6, 34],
        [6, 22, 38],
        [6, 24, 42],
        [6, 26, 46],
        [6, 28, 50],
        [6, 30, 54],
        [6, 32, 58],
        [6, 34, 62],
        [6, 26, 46, 66],
        [6, 26, 48, 70],
        [6, 26, 50, 74],
        [6, 30, 54, 78],
        [6, 30, 56, 82],
        [6, 30, 58, 86],
        [6, 34, 62, 90],
        [6, 28, 50, 72, 94],
        [6, 26, 50, 74, 98],
        [6, 30, 54, 78, 102],
        [6, 28, 54, 80, 106],
        [6, 32, 58, 84, 110],
        [6, 30, 58, 86, 114],
        [6, 34, 62, 90, 118],
        [6, 26, 50, 74, 98, 122],
        [6, 30, 54, 78, 102, 126],
        [6, 26, 52, 78, 104, 130],
        [6, 30, 56, 82, 108, 134],
        [6, 34, 60, 86, 112, 138],
        [6, 30, 58, 86, 114, 142],
        [6, 34, 62, 90, 118, 146],
        [6, 30, 54, 78, 102, 126, 150],
        [6, 24, 50, 76, 102, 128, 154],
        [6, 28, 54, 80, 106, 132, 158],
        [6, 32, 58, 84, 110, 136, 162],
        [6, 26, 54, 82, 110, 138, 166],
        [6, 30, 58, 86, 114, 142, 170]
      ];
      var G15 = (1 << 10) | (1 << 8) | (1 << 5) | (1 << 4) | (1 << 2) | (1 << 1) | (1 << 0);
      var G18 = (1 << 12) | (1 << 11) | (1 << 10) | (1 << 9) | (1 << 8) | (1 << 5) | (1 << 2) | (1 << 0);
      var G15_MASK = (1 << 14) | (1 << 12) | (1 << 10) | (1 << 4) | (1 << 1);
  
      var _this = {};
  
      var getBCHDigit = function(data) {
        var digit = 0;
        while (data != 0) {
          digit += 1;
          data >>>= 1;
        }
        return digit;
      };
  
      _this.getBCHTypeInfo = function(data) {
        var d = data << 10;
        while (getBCHDigit(d) - getBCHDigit(G15) >= 0) {
          d ^= (G15 << (getBCHDigit(d) - getBCHDigit(G15) ) );
        }
        return ( (data << 10) | d) ^ G15_MASK;
      };
  
      _this.getBCHTypeNumber = function(data) {
        var d = data << 12;
        while (getBCHDigit(d) - getBCHDigit(G18) >= 0) {
          d ^= (G18 << (getBCHDigit(d) - getBCHDigit(G18) ) );
        }
        return (data << 12) | d;
      };
  
      _this.getPatternPosition = function(typeNumber) {
        return PATTERN_POSITION_TABLE[typeNumber - 1];
      };
  
      _this.getMaskFunction = function(maskPattern) {
  
        switch (maskPattern) {
  
        case QRMaskPattern.PATTERN000 :
          return function(i, j) { return (i + j) % 2 == 0; };
        case QRMaskPattern.PATTERN001 :
          return function(i, j) { return i % 2 == 0; };
        case QRMaskPattern.PATTERN010 :
          return function(i, j) { return j % 3 == 0; };
        case QRMaskPattern.PATTERN011 :
          return function(i, j) { return (i + j) % 3 == 0; };
        case QRMaskPattern.PATTERN100 :
          return function(i, j) { return (Math.floor(i / 2) + Math.floor(j / 3) ) % 2 == 0; };
        case QRMaskPattern.PATTERN101 :
          return function(i, j) { return (i * j) % 2 + (i * j) % 3 == 0; };
        case QRMaskPattern.PATTERN110 :
          return function(i, j) { return ( (i * j) % 2 + (i * j) % 3) % 2 == 0; };
        case QRMaskPattern.PATTERN111 :
          return function(i, j) { return ( (i * j) % 3 + (i + j) % 2) % 2 == 0; };
  
        default :
          throw 'bad maskPattern:' + maskPattern;
        }
      };
  
      _this.getErrorCorrectPolynomial = function(errorCorrectLength) {
        var a = qrPolynomial([1], 0);
        for (var i = 0; i < errorCorrectLength; i += 1) {
          a = a.multiply(qrPolynomial([1, QRMath.gexp(i)], 0) );
        }
        return a;
      };
  
      _this.getLengthInBits = function(mode, type) {
  
        if (1 <= type && type < 10) {
  
          // 1 - 9
  
          switch(mode) {
          case QRMode.MODE_NUMBER    : return 10;
          case QRMode.MODE_ALPHA_NUM : return 9;
          case QRMode.MODE_8BIT_BYTE : return 8;
          case QRMode.MODE_KANJI     : return 8;
          default :
            throw 'mode:' + mode;
          }
  
        } else if (type < 27) {
  
          // 10 - 26
  
          switch(mode) {
          case QRMode.MODE_NUMBER    : return 12;
          case QRMode.MODE_ALPHA_NUM : return 11;
          case QRMode.MODE_8BIT_BYTE : return 16;
          case QRMode.MODE_KANJI     : return 10;
          default :
            throw 'mode:' + mode;
          }
  
        } else if (type < 41) {
  
          // 27 - 40
  
          switch(mode) {
          case QRMode.MODE_NUMBER    : return 14;
          case QRMode.MODE_ALPHA_NUM : return 13;
          case QRMode.MODE_8BIT_BYTE : return 16;
          case QRMode.MODE_KANJI     : return 12;
          default :
            throw 'mode:' + mode;
          }
  
        } else {
          throw 'type:' + type;
        }
      };
  
      _this.getLostPoint = function(qrcode) {
  
        var moduleCount = qrcode.getModuleCount();
  
        var lostPoint = 0;
  
        // LEVEL1
  
        for (var row = 0; row < moduleCount; row += 1) {
          for (var col = 0; col < moduleCount; col += 1) {
  
            var sameCount = 0;
            var dark = qrcode.isDark(row, col);
  
            for (var r = -1; r <= 1; r += 1) {
  
              if (row + r < 0 || moduleCount <= row + r) {
                continue;
              }
  
              for (var c = -1; c <= 1; c += 1) {
  
                if (col + c < 0 || moduleCount <= col + c) {
                  continue;
                }
  
                if (r == 0 && c == 0) {
                  continue;
                }
  
                if (dark == qrcode.isDark(row + r, col + c) ) {
                  sameCount += 1;
                }
              }
            }
  
            if (sameCount > 5) {
              lostPoint += (3 + sameCount - 5);
            }
          }
        };
  
        // LEVEL2
  
        for (var row = 0; row < moduleCount - 1; row += 1) {
          for (var col = 0; col < moduleCount - 1; col += 1) {
            var count = 0;
            if (qrcode.isDark(row, col) ) count += 1;
            if (qrcode.isDark(row + 1, col) ) count += 1;
            if (qrcode.isDark(row, col + 1) ) count += 1;
            if (qrcode.isDark(row + 1, col + 1) ) count += 1;
            if (count == 0 || count == 4) {
              lostPoint += 3;
            }
          }
        }
  
        // LEVEL3
  
        for (var row = 0; row < moduleCount; row += 1) {
          for (var col = 0; col < moduleCount - 6; col += 1) {
            if (qrcode.isDark(row, col)
                && !qrcode.isDark(row, col + 1)
                &&  qrcode.isDark(row, col + 2)
                &&  qrcode.isDark(row, col + 3)
                &&  qrcode.isDark(row, col + 4)
                && !qrcode.isDark(row, col + 5)
                &&  qrcode.isDark(row, col + 6) ) {
              lostPoint += 40;
            }
          }
        }
  
        for (var col = 0; col < moduleCount; col += 1) {
          for (var row = 0; row < moduleCount - 6; row += 1) {
            if (qrcode.isDark(row, col)
                && !qrcode.isDark(row + 1, col)
                &&  qrcode.isDark(row + 2, col)
                &&  qrcode.isDark(row + 3, col)
                &&  qrcode.isDark(row + 4, col)
                && !qrcode.isDark(row + 5, col)
                &&  qrcode.isDark(row + 6, col) ) {
              lostPoint += 40;
            }
          }
        }
  
        // LEVEL4
  
        var darkCount = 0;
  
        for (var col = 0; col < moduleCount; col += 1) {
          for (var row = 0; row < moduleCount; row += 1) {
            if (qrcode.isDark(row, col) ) {
              darkCount += 1;
            }
          }
        }
  
        var ratio = Math.abs(100 * darkCount / moduleCount / moduleCount - 50) / 5;
        lostPoint += ratio * 10;
  
        return lostPoint;
      };
  
      return _this;
    }();
  
    //---------------------------------------------------------------------
    // QRMath
    //---------------------------------------------------------------------
  
    var QRMath = function() {
  
      var EXP_TABLE = new Array(256);
      var LOG_TABLE = new Array(256);
  
      // initialize tables
      for (var i = 0; i < 8; i += 1) {
        EXP_TABLE[i] = 1 << i;
      }
      for (var i = 8; i < 256; i += 1) {
        EXP_TABLE[i] = EXP_TABLE[i - 4]
          ^ EXP_TABLE[i - 5]
          ^ EXP_TABLE[i - 6]
          ^ EXP_TABLE[i - 8];
      }
      for (var i = 0; i < 255; i += 1) {
        LOG_TABLE[EXP_TABLE[i] ] = i;
      }
  
      var _this = {};
  
      _this.glog = function(n) {
  
        if (n < 1) {
          throw 'glog(' + n + ')';
        }
  
        return LOG_TABLE[n];
      };
  
      _this.gexp = function(n) {
  
        while (n < 0) {
          n += 255;
        }
  
        while (n >= 256) {
          n -= 255;
        }
  
        return EXP_TABLE[n];
      };
  
      return _this;
    }();
  
    //---------------------------------------------------------------------
    // qrPolynomial
    //---------------------------------------------------------------------
  
    function qrPolynomial(num, shift) {
  
      if (typeof num.length == 'undefined') {
        throw num.length + '/' + shift;
      }
  
      var _num = function() {
        var offset = 0;
        while (offset < num.length && num[offset] == 0) {
          offset += 1;
        }
        var _num = new Array(num.length - offset + shift);
        for (var i = 0; i < num.length - offset; i += 1) {
          _num[i] = num[i + offset];
        }
        return _num;
      }();
  
      var _this = {};
  
      _this.getAt = function(index) {
        return _num[index];
      };
  
      _this.getLength = function() {
        return _num.length;
      };
  
      _this.multiply = function(e) {
  
        var num = new Array(_this.getLength() + e.getLength() - 1);
  
        for (var i = 0; i < _this.getLength(); i += 1) {
          for (var j = 0; j < e.getLength(); j += 1) {
            num[i + j] ^= QRMath.gexp(QRMath.glog(_this.getAt(i) ) + QRMath.glog(e.getAt(j) ) );
          }
        }
  
        return qrPolynomial(num, 0);
      };
  
      _this.mod = function(e) {
  
        if (_this.getLength() - e.getLength() < 0) {
          return _this;
        }
  
        var ratio = QRMath.glog(_this.getAt(0) ) - QRMath.glog(e.getAt(0) );
  
        var num = new Array(_this.getLength() );
        for (var i = 0; i < _this.getLength(); i += 1) {
          num[i] = _this.getAt(i);
        }
  
        for (var i = 0; i < e.getLength(); i += 1) {
          num[i] ^= QRMath.gexp(QRMath.glog(e.getAt(i) ) + ratio);
        }
  
        // recursive call
        return qrPolynomial(num, 0).mod(e);
      };
  
      return _this;
    };
  
    //---------------------------------------------------------------------
    // QRRSBlock
    //---------------------------------------------------------------------
  
    var QRRSBlock = function() {
  
      var RS_BLOCK_TABLE = [
  
        // L
        // M
        // Q
        // H
  
        // 1
        [1, 26, 19],
        [1, 26, 16],
        [1, 26, 13],
        [1, 26, 9],
  
        // 2
        [1, 44, 34],
        [1, 44, 28],
        [1, 44, 22],
        [1, 44, 16],
  
        // 3
        [1, 70, 55],
        [1, 70, 44],
        [2, 35, 17],
        [2, 35, 13],
  
        // 4
        [1, 100, 80],
        [2, 50, 32],
        [2, 50, 24],
        [4, 25, 9],
  
        // 5
        [1, 134, 108],
        [2, 67, 43],
        [2, 33, 15, 2, 34, 16],
        [2, 33, 11, 2, 34, 12],
  
        // 6
        [2, 86, 68],
        [4, 43, 27],
        [4, 43, 19],
        [4, 43, 15],
  
        // 7
        [2, 98, 78],
        [4, 49, 31],
        [2, 32, 14, 4, 33, 15],
        [4, 39, 13, 1, 40, 14],
  
        // 8
        [2, 121, 97],
        [2, 60, 38, 2, 61, 39],
        [4, 40, 18, 2, 41, 19],
        [4, 40, 14, 2, 41, 15],
  
        // 9
        [2, 146, 116],
        [3, 58, 36, 2, 59, 37],
        [4, 36, 16, 4, 37, 17],
        [4, 36, 12, 4, 37, 13],
  
        // 10
        [2, 86, 68, 2, 87, 69],
        [4, 69, 43, 1, 70, 44],
        [6, 43, 19, 2, 44, 20],
        [6, 43, 15, 2, 44, 16],
  
        // 11
        [4, 101, 81],
        [1, 80, 50, 4, 81, 51],
        [4, 50, 22, 4, 51, 23],
        [3, 36, 12, 8, 37, 13],
  
        // 12
        [2, 116, 92, 2, 117, 93],
        [6, 58, 36, 2, 59, 37],
        [4, 46, 20, 6, 47, 21],
        [7, 42, 14, 4, 43, 15],
  
        // 13
        [4, 133, 107],
        [8, 59, 37, 1, 60, 38],
        [8, 44, 20, 4, 45, 21],
        [12, 33, 11, 4, 34, 12],
  
        // 14
        [3, 145, 115, 1, 146, 116],
        [4, 64, 40, 5, 65, 41],
        [11, 36, 16, 5, 37, 17],
        [11, 36, 12, 5, 37, 13],
  
        // 15
        [5, 109, 87, 1, 110, 88],
        [5, 65, 41, 5, 66, 42],
        [5, 54, 24, 7, 55, 25],
        [11, 36, 12, 7, 37, 13],
  
        // 16
        [5, 122, 98, 1, 123, 99],
        [7, 73, 45, 3, 74, 46],
        [15, 43, 19, 2, 44, 20],
        [3, 45, 15, 13, 46, 16],
  
        // 17
        [1, 135, 107, 5, 136, 108],
        [10, 74, 46, 1, 75, 47],
        [1, 50, 22, 15, 51, 23],
        [2, 42, 14, 17, 43, 15],
  
        // 18
        [5, 150, 120, 1, 151, 121],
        [9, 69, 43, 4, 70, 44],
        [17, 50, 22, 1, 51, 23],
        [2, 42, 14, 19, 43, 15],
  
        // 19
        [3, 141, 113, 4, 142, 114],
        [3, 70, 44, 11, 71, 45],
        [17, 47, 21, 4, 48, 22],
        [9, 39, 13, 16, 40, 14],
  
        // 20
        [3, 135, 107, 5, 136, 108],
        [3, 67, 41, 13, 68, 42],
        [15, 54, 24, 5, 55, 25],
        [15, 43, 15, 10, 44, 16],
  
        // 21
        [4, 144, 116, 4, 145, 117],
        [17, 68, 42],
        [17, 50, 22, 6, 51, 23],
        [19, 46, 16, 6, 47, 17],
  
        // 22
        [2, 139, 111, 7, 140, 112],
        [17, 74, 46],
        [7, 54, 24, 16, 55, 25],
        [34, 37, 13],
  
        // 23
        [4, 151, 121, 5, 152, 122],
        [4, 75, 47, 14, 76, 48],
        [11, 54, 24, 14, 55, 25],
        [16, 45, 15, 14, 46, 16],
  
        // 24
        [6, 147, 117, 4, 148, 118],
        [6, 73, 45, 14, 74, 46],
        [11, 54, 24, 16, 55, 25],
        [30, 46, 16, 2, 47, 17],
  
        // 25
        [8, 132, 106, 4, 133, 107],
        [8, 75, 47, 13, 76, 48],
        [7, 54, 24, 22, 55, 25],
        [22, 45, 15, 13, 46, 16],
  
        // 26
        [10, 142, 114, 2, 143, 115],
        [19, 74, 46, 4, 75, 47],
        [28, 50, 22, 6, 51, 23],
        [33, 46, 16, 4, 47, 17],
  
        // 27
        [8, 152, 122, 4, 153, 123],
        [22, 73, 45, 3, 74, 46],
        [8, 53, 23, 26, 54, 24],
        [12, 45, 15, 28, 46, 16],
  
        // 28
        [3, 147, 117, 10, 148, 118],
        [3, 73, 45, 23, 74, 46],
        [4, 54, 24, 31, 55, 25],
        [11, 45, 15, 31, 46, 16],
  
        // 29
        [7, 146, 116, 7, 147, 117],
        [21, 73, 45, 7, 74, 46],
        [1, 53, 23, 37, 54, 24],
        [19, 45, 15, 26, 46, 16],
  
        // 30
        [5, 145, 115, 10, 146, 116],
        [19, 75, 47, 10, 76, 48],
        [15, 54, 24, 25, 55, 25],
        [23, 45, 15, 25, 46, 16],
  
        // 31
        [13, 145, 115, 3, 146, 116],
        [2, 74, 46, 29, 75, 47],
        [42, 54, 24, 1, 55, 25],
        [23, 45, 15, 28, 46, 16],
  
        // 32
        [17, 145, 115],
        [10, 74, 46, 23, 75, 47],
        [10, 54, 24, 35, 55, 25],
        [19, 45, 15, 35, 46, 16],
  
        // 33
        [17, 145, 115, 1, 146, 116],
        [14, 74, 46, 21, 75, 47],
        [29, 54, 24, 19, 55, 25],
        [11, 45, 15, 46, 46, 16],
  
        // 34
        [13, 145, 115, 6, 146, 116],
        [14, 74, 46, 23, 75, 47],
        [44, 54, 24, 7, 55, 25],
        [59, 46, 16, 1, 47, 17],
  
        // 35
        [12, 151, 121, 7, 152, 122],
        [12, 75, 47, 26, 76, 48],
        [39, 54, 24, 14, 55, 25],
        [22, 45, 15, 41, 46, 16],
  
        // 36
        [6, 151, 121, 14, 152, 122],
        [6, 75, 47, 34, 76, 48],
        [46, 54, 24, 10, 55, 25],
        [2, 45, 15, 64, 46, 16],
  
        // 37
        [17, 152, 122, 4, 153, 123],
        [29, 74, 46, 14, 75, 47],
        [49, 54, 24, 10, 55, 25],
        [24, 45, 15, 46, 46, 16],
  
        // 38
        [4, 152, 122, 18, 153, 123],
        [13, 74, 46, 32, 75, 47],
        [48, 54, 24, 14, 55, 25],
        [42, 45, 15, 32, 46, 16],
  
        // 39
        [20, 147, 117, 4, 148, 118],
        [40, 75, 47, 7, 76, 48],
        [43, 54, 24, 22, 55, 25],
        [10, 45, 15, 67, 46, 16],
  
        // 40
        [19, 148, 118, 6, 149, 119],
        [18, 75, 47, 31, 76, 48],
        [34, 54, 24, 34, 55, 25],
        [20, 45, 15, 61, 46, 16]
      ];
  
      var qrRSBlock = function(totalCount, dataCount) {
        var _this = {};
        _this.totalCount = totalCount;
        _this.dataCount = dataCount;
        return _this;
      };
  
      var _this = {};
  
      var getRsBlockTable = function(typeNumber, errorCorrectionLevel) {
  
        switch(errorCorrectionLevel) {
        case QRErrorCorrectionLevel.L :
          return RS_BLOCK_TABLE[(typeNumber - 1) * 4 + 0];
        case QRErrorCorrectionLevel.M :
          return RS_BLOCK_TABLE[(typeNumber - 1) * 4 + 1];
        case QRErrorCorrectionLevel.Q :
          return RS_BLOCK_TABLE[(typeNumber - 1) * 4 + 2];
        case QRErrorCorrectionLevel.H :
          return RS_BLOCK_TABLE[(typeNumber - 1) * 4 + 3];
        default :
          return undefined;
        }
      };
  
      _this.getRSBlocks = function(typeNumber, errorCorrectionLevel) {
  
        var rsBlock = getRsBlockTable(typeNumber, errorCorrectionLevel);
  
        if (typeof rsBlock == 'undefined') {
          throw 'bad rs block @ typeNumber:' + typeNumber +
              '/errorCorrectionLevel:' + errorCorrectionLevel;
        }
  
        var length = rsBlock.length / 3;
  
        var list = [];
  
        for (var i = 0; i < length; i += 1) {
  
          var count = rsBlock[i * 3 + 0];
          var totalCount = rsBlock[i * 3 + 1];
          var dataCount = rsBlock[i * 3 + 2];
  
          for (var j = 0; j < count; j += 1) {
            list.push(qrRSBlock(totalCount, dataCount) );
          }
        }
  
        return list;
      };
  
      return _this;
    }();
  
    //---------------------------------------------------------------------
    // qrBitBuffer
    //---------------------------------------------------------------------
  
    var qrBitBuffer = function() {
  
      var _buffer = [];
      var _length = 0;
  
      var _this = {};
  
      _this.getBuffer = function() {
        return _buffer;
      };
  
      _this.getAt = function(index) {
        var bufIndex = Math.floor(index / 8);
        return ( (_buffer[bufIndex] >>> (7 - index % 8) ) & 1) == 1;
      };
  
      _this.put = function(num, length) {
        for (var i = 0; i < length; i += 1) {
          _this.putBit( ( (num >>> (length - i - 1) ) & 1) == 1);
        }
      };
  
      _this.getLengthInBits = function() {
        return _length;
      };
  
      _this.putBit = function(bit) {
  
        var bufIndex = Math.floor(_length / 8);
        if (_buffer.length <= bufIndex) {
          _buffer.push(0);
        }
  
        if (bit) {
          _buffer[bufIndex] |= (0x80 >>> (_length % 8) );
        }
  
        _length += 1;
      };
  
      return _this;
    };
  
    //---------------------------------------------------------------------
    // qrNumber
    //---------------------------------------------------------------------
  
    var qrNumber = function(data) {
  
      var _mode = QRMode.MODE_NUMBER;
      var _data = data;
  
      var _this = {};
  
      _this.getMode = function() {
        return _mode;
      };
  
      _this.getLength = function(buffer) {
        return _data.length;
      };
  
      _this.write = function(buffer) {
  
        var data = _data;
  
        var i = 0;
  
        while (i + 2 < data.length) {
          buffer.put(strToNum(data.substring(i, i + 3) ), 10);
          i += 3;
        }
  
        if (i < data.length) {
          if (data.length - i == 1) {
            buffer.put(strToNum(data.substring(i, i + 1) ), 4);
          } else if (data.length - i == 2) {
            buffer.put(strToNum(data.substring(i, i + 2) ), 7);
          }
        }
      };
  
      var strToNum = function(s) {
        var num = 0;
        for (var i = 0; i < s.length; i += 1) {
          num = num * 10 + chatToNum(s.charAt(i) );
        }
        return num;
      };
  
      var chatToNum = function(c) {
        if ('0' <= c && c <= '9') {
          return c.charCodeAt(0) - '0'.charCodeAt(0);
        }
        throw 'illegal char :' + c;
      };
  
      return _this;
    };
  
    //---------------------------------------------------------------------
    // qrAlphaNum
    //---------------------------------------------------------------------
  
    var qrAlphaNum = function(data) {
  
      var _mode = QRMode.MODE_ALPHA_NUM;
      var _data = data;
  
      var _this = {};
  
      _this.getMode = function() {
        return _mode;
      };
  
      _this.getLength = function(buffer) {
        return _data.length;
      };
  
      _this.write = function(buffer) {
  
        var s = _data;
  
        var i = 0;
  
        while (i + 1 < s.length) {
          buffer.put(
            getCode(s.charAt(i) ) * 45 +
            getCode(s.charAt(i + 1) ), 11);
          i += 2;
        }
  
        if (i < s.length) {
          buffer.put(getCode(s.charAt(i) ), 6);
        }
      };
  
      var getCode = function(c) {
  
        if ('0' <= c && c <= '9') {
          return c.charCodeAt(0) - '0'.charCodeAt(0);
        } else if ('A' <= c && c <= 'Z') {
          return c.charCodeAt(0) - 'A'.charCodeAt(0) + 10;
        } else {
          switch (c) {
          case ' ' : return 36;
          case '$' : return 37;
          case '%' : return 38;
          case '*' : return 39;
          case '+' : return 40;
          case '-' : return 41;
          case '.' : return 42;
          case '/' : return 43;
          case ':' : return 44;
          default :
            throw 'illegal char :' + c;
          }
        }
      };
  
      return _this;
    };
  
    //---------------------------------------------------------------------
    // qr8BitByte
    //---------------------------------------------------------------------
  
    var qr8BitByte = function(data) {
  
      var _mode = QRMode.MODE_8BIT_BYTE;
      var _data = data;
      var _bytes = qrcode.stringToBytes(data);
  
      var _this = {};
  
      _this.getMode = function() {
        return _mode;
      };
  
      _this.getLength = function(buffer) {
        return _bytes.length;
      };
  
      _this.write = function(buffer) {
        for (var i = 0; i < _bytes.length; i += 1) {
          buffer.put(_bytes[i], 8);
        }
      };
  
      return _this;
    };
  
    //---------------------------------------------------------------------
    // qrKanji
    //---------------------------------------------------------------------
  
    var qrKanji = function(data) {
  
      var _mode = QRMode.MODE_KANJI;
      var _data = data;
  
      var stringToBytes = qrcode.stringToBytesFuncs['SJIS'];
      if (!stringToBytes) {
        throw 'sjis not supported.';
      }
      !function(c, code) {
        // self test for sjis support.
        var test = stringToBytes(c);
        if (test.length != 2 || ( (test[0] << 8) | test[1]) != code) {
          throw 'sjis not supported.';
        }
      }('\u53cb', 0x9746);
  
      var _bytes = stringToBytes(data);
  
      var _this = {};
  
      _this.getMode = function() {
        return _mode;
      };
  
      _this.getLength = function(buffer) {
        return ~~(_bytes.length / 2);
      };
  
      _this.write = function(buffer) {
  
        var data = _bytes;
  
        var i = 0;
  
        while (i + 1 < data.length) {
  
          var c = ( (0xff & data[i]) << 8) | (0xff & data[i + 1]);
  
          if (0x8140 <= c && c <= 0x9FFC) {
            c -= 0x8140;
          } else if (0xE040 <= c && c <= 0xEBBF) {
            c -= 0xC140;
          } else {
            throw 'illegal char at ' + (i + 1) + '/' + c;
          }
  
          c = ( (c >>> 8) & 0xff) * 0xC0 + (c & 0xff);
  
          buffer.put(c, 13);
  
          i += 2;
        }
  
        if (i < data.length) {
          throw 'illegal char at ' + (i + 1);
        }
      };
  
      return _this;
    };
  
    //=====================================================================
    // GIF Support etc.
    //
  
    //---------------------------------------------------------------------
    // byteArrayOutputStream
    //---------------------------------------------------------------------
  
    var byteArrayOutputStream = function() {
  
      var _bytes = [];
  
      var _this = {};
  
      _this.writeByte = function(b) {
        _bytes.push(b & 0xff);
      };
  
      _this.writeShort = function(i) {
        _this.writeByte(i);
        _this.writeByte(i >>> 8);
      };
  
      _this.writeBytes = function(b, off, len) {
        off = off || 0;
        len = len || b.length;
        for (var i = 0; i < len; i += 1) {
          _this.writeByte(b[i + off]);
        }
      };
  
      _this.writeString = function(s) {
        for (var i = 0; i < s.length; i += 1) {
          _this.writeByte(s.charCodeAt(i) );
        }
      };
  
      _this.toByteArray = function() {
        return _bytes;
      };
  
      _this.toString = function() {
        var s = '';
        s += '[';
        for (var i = 0; i < _bytes.length; i += 1) {
          if (i > 0) {
            s += ',';
          }
          s += _bytes[i];
        }
        s += ']';
        return s;
      };
  
      return _this;
    };
  
    //---------------------------------------------------------------------
    // base64EncodeOutputStream
    //---------------------------------------------------------------------
  
    var base64EncodeOutputStream = function() {
  
      var _buffer = 0;
      var _buflen = 0;
      var _length = 0;
      var _base64 = '';
  
      var _this = {};
  
      var writeEncoded = function(b) {
        _base64 += String.fromCharCode(encode(b & 0x3f) );
      };
  
      var encode = function(n) {
        if (n < 0) {
          // error.
        } else if (n < 26) {
          return 0x41 + n;
        } else if (n < 52) {
          return 0x61 + (n - 26);
        } else if (n < 62) {
          return 0x30 + (n - 52);
        } else if (n == 62) {
          return 0x2b;
        } else if (n == 63) {
          return 0x2f;
        }
        throw 'n:' + n;
      };
  
      _this.writeByte = function(n) {
  
        _buffer = (_buffer << 8) | (n & 0xff);
        _buflen += 8;
        _length += 1;
  
        while (_buflen >= 6) {
          writeEncoded(_buffer >>> (_buflen - 6) );
          _buflen -= 6;
        }
      };
  
      _this.flush = function() {
  
        if (_buflen > 0) {
          writeEncoded(_buffer << (6 - _buflen) );
          _buffer = 0;
          _buflen = 0;
        }
  
        if (_length % 3 != 0) {
          // padding
          var padlen = 3 - _length % 3;
          for (var i = 0; i < padlen; i += 1) {
            _base64 += '=';
          }
        }
      };
  
      _this.toString = function() {
        return _base64;
      };
  
      return _this;
    };
  
    //---------------------------------------------------------------------
    // base64DecodeInputStream
    //---------------------------------------------------------------------
  
    var base64DecodeInputStream = function(str) {
  
      var _str = str;
      var _pos = 0;
      var _buffer = 0;
      var _buflen = 0;
  
      var _this = {};
  
      _this.read = function() {
  
        while (_buflen < 8) {
  
          if (_pos >= _str.length) {
            if (_buflen == 0) {
              return -1;
            }
            throw 'unexpected end of file./' + _buflen;
          }
  
          var c = _str.charAt(_pos);
          _pos += 1;
  
          if (c == '=') {
            _buflen = 0;
            return -1;
          } else if (c.match(/^\s$/) ) {
            // ignore if whitespace.
            continue;
          }
  
          _buffer = (_buffer << 6) | decode(c.charCodeAt(0) );
          _buflen += 6;
        }
  
        var n = (_buffer >>> (_buflen - 8) ) & 0xff;
        _buflen -= 8;
        return n;
      };
  
      var decode = function(c) {
        if (0x41 <= c && c <= 0x5a) {
          return c - 0x41;
        } else if (0x61 <= c && c <= 0x7a) {
          return c - 0x61 + 26;
        } else if (0x30 <= c && c <= 0x39) {
          return c - 0x30 + 52;
        } else if (c == 0x2b) {
          return 62;
        } else if (c == 0x2f) {
          return 63;
        } else {
          throw 'c:' + c;
        }
      };
  
      return _this;
    };
  
    //---------------------------------------------------------------------
    // gifImage (B/W)
    //---------------------------------------------------------------------
  
    var gifImage = function(width, height) {
  
      var _width = width;
      var _height = height;
      var _data = new Array(width * height);
  
      var _this = {};
  
      _this.setPixel = function(x, y, pixel) {
        _data[y * _width + x] = pixel;
      };
  
      _this.write = function(out) {
  
        //---------------------------------
        // GIF Signature
  
        out.writeString('GIF87a');
  
        //---------------------------------
        // Screen Descriptor
  
        out.writeShort(_width);
        out.writeShort(_height);
  
        out.writeByte(0x80); // 2bit
        out.writeByte(0);
        out.writeByte(0);
  
        //---------------------------------
        // Global Color Map
  
        // black
        out.writeByte(0x00);
        out.writeByte(0x00);
        out.writeByte(0x00);
  
        // white
        out.writeByte(0xff);
        out.writeByte(0xff);
        out.writeByte(0xff);
  
        //---------------------------------
        // Image Descriptor
  
        out.writeString(',');
        out.writeShort(0);
        out.writeShort(0);
        out.writeShort(_width);
        out.writeShort(_height);
        out.writeByte(0);
  
        //---------------------------------
        // Local Color Map
  
        //---------------------------------
        // Raster Data
  
        var lzwMinCodeSize = 2;
        var raster = getLZWRaster(lzwMinCodeSize);
  
        out.writeByte(lzwMinCodeSize);
  
        var offset = 0;
  
        while (raster.length - offset > 255) {
          out.writeByte(255);
          out.writeBytes(raster, offset, 255);
          offset += 255;
        }
  
        out.writeByte(raster.length - offset);
        out.writeBytes(raster, offset, raster.length - offset);
        out.writeByte(0x00);
  
        //---------------------------------
        // GIF Terminator
        out.writeString(';');
      };
  
      var bitOutputStream = function(out) {
  
        var _out = out;
        var _bitLength = 0;
        var _bitBuffer = 0;
  
        var _this = {};
  
        _this.write = function(data, length) {
  
          if ( (data >>> length) != 0) {
            throw 'length over';
          }
  
          while (_bitLength + length >= 8) {
            _out.writeByte(0xff & ( (data << _bitLength) | _bitBuffer) );
            length -= (8 - _bitLength);
            data >>>= (8 - _bitLength);
            _bitBuffer = 0;
            _bitLength = 0;
          }
  
          _bitBuffer = (data << _bitLength) | _bitBuffer;
          _bitLength = _bitLength + length;
        };
  
        _this.flush = function() {
          if (_bitLength > 0) {
            _out.writeByte(_bitBuffer);
          }
        };
  
        return _this;
      };
  
      var getLZWRaster = function(lzwMinCodeSize) {
  
        var clearCode = 1 << lzwMinCodeSize;
        var endCode = (1 << lzwMinCodeSize) + 1;
        var bitLength = lzwMinCodeSize + 1;
  
        // Setup LZWTable
        var table = lzwTable();
  
        for (var i = 0; i < clearCode; i += 1) {
          table.add(String.fromCharCode(i) );
        }
        table.add(String.fromCharCode(clearCode) );
        table.add(String.fromCharCode(endCode) );
  
        var byteOut = byteArrayOutputStream();
        var bitOut = bitOutputStream(byteOut);
  
        // clear code
        bitOut.write(clearCode, bitLength);
  
        var dataIndex = 0;
  
        var s = String.fromCharCode(_data[dataIndex]);
        dataIndex += 1;
  
        while (dataIndex < _data.length) {
  
          var c = String.fromCharCode(_data[dataIndex]);
          dataIndex += 1;
  
          if (table.contains(s + c) ) {
  
            s = s + c;
  
          } else {
  
            bitOut.write(table.indexOf(s), bitLength);
  
            if (table.size() < 0xfff) {
  
              if (table.size() == (1 << bitLength) ) {
                bitLength += 1;
              }
  
              table.add(s + c);
            }
  
            s = c;
          }
        }
  
        bitOut.write(table.indexOf(s), bitLength);
  
        // end code
        bitOut.write(endCode, bitLength);
  
        bitOut.flush();
  
        return byteOut.toByteArray();
      };
  
      var lzwTable = function() {
  
        var _map = {};
        var _size = 0;
  
        var _this = {};
  
        _this.add = function(key) {
          if (_this.contains(key) ) {
            throw 'dup key:' + key;
          }
          _map[key] = _size;
          _size += 1;
        };
  
        _this.size = function() {
          return _size;
        };
  
        _this.indexOf = function(key) {
          return _map[key];
        };
  
        _this.contains = function(key) {
          return typeof _map[key] != 'undefined';
        };
  
        return _this;
      };
  
      return _this;
    };
  
    var createDataURL = function(width, height, getPixel) {
      var gif = gifImage(width, height);
      for (var y = 0; y < height; y += 1) {
        for (var x = 0; x < width; x += 1) {
          gif.setPixel(x, y, getPixel(x, y) );
        }
      }
  
      var b = byteArrayOutputStream();
      gif.write(b);
  
      var base64 = base64EncodeOutputStream();
      var bytes = b.toByteArray();
      for (var i = 0; i < bytes.length; i += 1) {
        base64.writeByte(bytes[i]);
      }
      base64.flush();
  
      return 'data:image/gif;base64,' + base64;
    };
  
    //---------------------------------------------------------------------
    // returns qrcode function.
  
    return qrcode;
  }();
  function codigoQR(url) {
    try {
      var q = qrcode(0, "M"); q.addData(url, "Byte"); q.make();
      var n = q.getModuleCount(), cam = "";
      for (var y = 0; y < n; y++) for (var x = 0; x < n; x++) if (q.isDark(y, x)) cam += "M" + x + " " + y + "h1v1h-1z";
      return '<svg viewBox="-2 -2 ' + (n + 4) + " " + (n + 4) + '" shape-rendering="crispEdges" aria-hidden="true"><rect x="-2" y="-2" width="' + (n + 4) + '" height="' + (n + 4) + '" fill="#fff"/><path d="' + cam + '" fill="#1d1b19"/></svg>';
    } catch (e) { return ""; }
  }
  function conQR(d, r, out) {
    var url = String(r.media || "");
    if (!/^https?:\/\//i.test(url) || !out.length) return out;
    var svg = codigoQR(url); if (!svg) return out;
    var h = out[0].html, k = h.lastIndexOf("</section>");
    if (h.indexOf('class="ficha') >= 0) { var e = h.indexOf("</div>", h.indexOf('class="ficha')); out[0] = { tipo: out[0].tipo, html: h.slice(0, e) + '<div class="qr-sello en-ficha">' + codigoQR(url) + "<span>" + esc(txt(d, "qr", "Escanéalo para verlo y oírlo")) + "</span></div>" + h.slice(e) }; return out; }
    out[0] = { tipo: out[0].tipo, html: h.slice(0, k) + '<div class="qr-sello">' + svg + "<span>" + esc(txt(d, "qr", "Escanéalo para verlo y oírlo")) + "</span></div>" + h.slice(k) };
    return out;
  }
  /** Cada recuerdo puede llevar su propio diseño (r.diseno): sus páginas toman esos colores y esa letra */
  function paginasRecuerdo(d, r, n) {
    var out = conQR(d, r, paginasRecuerdoBase(d, r, n));
    if (r.diseno && DISENOS.indexOf(r.diseno) >= 0 && r.diseno !== d.diseno)
      out = out.map(function (p) { return { tipo: p.tipo, html: p.html.replace('<section class="pg ', '<section class="pg ' + r.diseno + " ") }; });
    // Cada página sabe de qué recuerdo es: así el editor de la vista previa abre lo que la persona toca
    return out.map(function (p, k) { return { tipo: p.tipo, html: p.html.replace("<section ", '<section data-r="' + esc(r.id || "") + '" data-k="' + k + '" ') }; });
  }
  /**
   * Páginas armadas a mano (r.pg): cada página con su diseño (ly), sus fotos (f: las claves k de las fotos, en orden) y el
   * tamaño de las fotos (t: 60 a 100 %). Las fotos que no quedaron en ninguna página van al final, armadas solas.
   * Diseños: UNA, VERTICAL, COMPLETA, MARCO, DOS, TRES, CUATRO, SEIS (el máximo de fotos de cada uno es su número).
   */
  /*
   * Lo que cada página armada a mano puede llevar además (igual en la web, Android e iPhone):
   * fo, el fondo; es, el estilo de las fotos; in, fotos inclinadas como en un álbum pegado a mano;
   * tx, un texto corto de la página; ad, un adorno en la esquina.
   */
  var FONDOS = { blanco: 1, crema: 1, kraft: 1, salvia: 1, cielo: 1, rosa: 1, noche: 1, lacre: 1 };
  var ESTILOS = { borde: 1, polaroid: 1, redonda: 1, sombra: 1, esquinas: 1, cinta: 1 };
  var ADORNOS = {
    sello: MARCA,
    montana: '<svg viewBox="0 0 48 32" aria-hidden="true"><path d="M2 30 L17 9 L24 18 L32 5 L46 30" fill="none" stroke="currentColor" stroke-width="1.6" stroke-linejoin="round"/><path d="M29 10 L32 5 L35 10" fill="none" stroke="currentColor" stroke-width="1.6"/><circle cx="40" cy="8" r="2.6" fill="var(--oro)"/></svg>',
    brujula: '<svg viewBox="0 0 40 40" aria-hidden="true"><circle cx="20" cy="20" r="17" fill="none" stroke="currentColor" stroke-width="1.4"/><path d="M20 7 L24 20 L20 33 L16 20Z" fill="none" stroke="currentColor" stroke-width="1.3"/><path d="M20 7 L24 20 L16 20Z" fill="var(--lacre)"/><circle cx="20" cy="20" r="1.6" fill="var(--oro)"/></svg>',
    ramita: '<svg viewBox="0 0 48 40" aria-hidden="true"><path d="M4 36 C16 28 28 18 44 4" fill="none" stroke="currentColor" stroke-width="1.4"/><g fill="var(--monte)"><ellipse cx="14" cy="27" rx="5" ry="2.2" transform="rotate(-50 14 27)"/><ellipse cx="20" cy="30" rx="5" ry="2.2" transform="rotate(20 20 30)"/><ellipse cx="24" cy="18" rx="5" ry="2.2" transform="rotate(-55 24 18)"/><ellipse cx="30" cy="21" rx="5" ry="2.2" transform="rotate(15 30 21)"/><ellipse cx="34" cy="10" rx="5" ry="2.2" transform="rotate(-60 34 10)"/><ellipse cx="40" cy="12" rx="4.5" ry="2" transform="rotate(10 40 12)"/></g></svg>',
    sol: '<svg viewBox="0 0 40 40" aria-hidden="true"><circle cx="20" cy="20" r="8" fill="var(--sol)" stroke="var(--oro)" stroke-width="1.2"/><g stroke="var(--oro)" stroke-width="1.4" stroke-linecap="round"><path d="M20 3v5M20 32v5M3 20h5M32 20h5M8 8l3.5 3.5M28.5 28.5L32 32M8 32l3.5-3.5M28.5 11.5L32 8"/></g></svg>',
    corazon: '<svg viewBox="0 0 40 36" aria-hidden="true"><path d="M20 33 C6 23 2 16 2 10 A8.5 8.5 0 0 1 20 7 A8.5 8.5 0 0 1 38 10 C38 16 34 23 20 33Z" fill="none" stroke="var(--lacre)" stroke-width="1.6"/></svg>'
  };
  function adornarPagina(pg0, p) {
    var cl = [];
    if (FONDOS[p.fo]) cl.push("fo-" + p.fo);
    if (ESTILOS[p.es]) cl.push("es-" + p.es);
    if (p.in) cl.push("inc");
    var extra = "";
    if (p.tx) extra += '<p class="pg-tx">' + esc(String(p.tx).slice(0, 160)) + "</p>";
    if (ADORNOS[p.ad]) extra += '<i class="adorno ad-' + p.ad + '">' + ADORNOS[p.ad] + "</i>";
    if (!cl.length && !extra) return pg0;
    var h = pg0.html;
    if (cl.length) h = h.replace(/^<section class="([^"]*)"/, '<section class="$1 ' + cl.join(" ") + '"');
    if (extra) h = h.replace(/<\/section>$/, extra + "</section>");
    return { tipo: pg0.tipo, html: h };
  }
  var CUPO = { UNA: 1, VERTICAL: 1, COMPLETA: 1, MARCO: 1, DOS: 2, TRES: 3, CUATRO: 4, SEIS: 6 };
  function paginasManuales(d, r, n, fs) {
    var out = [], usadas = {}, porK = {};
    fs.forEach(function (f) { if (f.k != null) porK[f.k] = f; });
    r.pg.forEach(function (p, j) {
      var ly = CUPO[p.ly] ? p.ly : "UNA", gs = (p.f || []).map(function (k) { return porK[k]; }).filter(Boolean).slice(0, CUPO[ly]);
      gs.forEach(function (f) { usadas[f.k] = 1; });
      var con = out.length === 0, fi = con ? ficha(d, r, true) : "", t = num(p.t, 60, 100, 100), pg0;
      if (!gs.length) { if (con && (r.titulo || r.nota)) out.push(pag("cita", '<div class="cita-c"><p class="cita-t' + aMano(r.nota || r.titulo) + '">' + esc(r.nota || r.titulo) + '</p><p class="meta">' + pie(d, r) + "</p></div>")); return; }
      if (ly === "COMPLETA") pg0 = pag("completa", foto(gs[0], "sangre") + (con ? '<div class="pie-sobre">' + pie(d, r) + "</div>" : ""));
      else if (ly === "VERTICAL") pg0 = sola(d, r, gs[0], "una-v", con, n + j);
      else if (ly === "MARCO") pg0 = sola(d, r, gs[0], "marco", con, n + j);
      else if (gs.length === 1) pg0 = sola(d, r, gs[0], "una", con, n + j);
      else if (gs.length === 2) pg0 = pag("dos", enLugar(d, gs[0], "a", "dos") + enLugar(d, gs[1], "b", "dos") + fi);
      else if (gs.length === 3) pg0 = pag("tres", (con ? ficha(d, r, true, "arriba") : "") + enLugar(d, gs[0], "a", "tres") + enLugar(d, gs[1], "b", "tres") + enLugar(d, gs[2], "c", "tres"), con ? "" : "sin-ficha");
      else if (gs.length === 4) pg0 = pag("cuatro", (con ? ficha(d, r, true, "arriba") : "") + gs.map(function (f, k) { return enLugar(d, f, "c" + k, con ? "cuatro" : "cuatro-s"); }).join(""), con ? "" : "sin-ficha");
      else pg0 = pag("seis", (con ? ficha(d, r, true, "arriba") : "") + gs.map(function (f, k) { return gs.length === 5 && k === 4 ? foto(f, "s4 ult") : enLugar(d, f, "s" + k, con ? "seis" : "seis-s"); }).join(""), con ? "" : "sin-ficha");
      // Fotos más pequeñas: se encogen dentro de su lugar, sin moverse
      if (t < 100) pg0.html = pg0.html.replace(/^<section class="([^"]*)"/, '<section class="$1 tam" style="--t:' + (t / 100) + '"');
      out.push(adornarPagina(pg0, p));
    });
    var resto = fs.filter(function (f) { return !usadas[f.k]; });
    if (resto.length) out = out.concat(paginasRecuerdoBase(d, { fotos: resto, fecha: r.fecha, ly: "MOSAICO" }, n + out.length).map(function (p) { return { tipo: p.tipo, html: p.html.replace('class="ficha', 'class="ficha oculta') }; }));
    return out;
  }
  /* ---------- Fotos enteras ----------
   * Una foto sola nunca se recorta; en las páginas de varias se acepta una
   * pizca, y si perdería más (un afiche, una captura, la Brújula, una panorámica) va completa y con su propia proporción, montada sobre el papel. Si la persona ya
   * la encuadró o la acercó, se respeta lo que hizo. Las medidas en milímetros son las de las plantillas del estilo. */
  function altoPag(d) { return formato(d) === "VERTICAL" ? 280 : 210; }
  function corte(f, w, h) { if (!f.w || !f.h || f.fx != null || f.fy != null || (f.z || 100) > 100) return 0; var a = f.w / f.h, b = w / h; return 1 - Math.min(a / b, b / a); }
  function lugar(d, t, c) {
    var v = formato(d) === "VERTICAL";
    return { una: [210, v ? 184 : 136], "una-v": [v ? 132 : 120, v ? 280 : 210], marco: [162, v ? 196 : 132], dos: c === "a" ? [210, v ? 160 : 118] : [84, v ? 100 : 72], tres: c === "a" ? [182, v ? 128 : 89] : [89.5, v ? 91 : 60],
      cuatro: [89.5, v ? 109.5 : 74.5], "cuatro-s": [89.5, v ? 124.5 : 89.5], seis: [89.5, v ? 71 : 48], "seis-s": [89.5, v ? 81 : 59] }[t];
  }
  function encajar(f, w, h) { var a = f.w / f.h; return a > w / h ? [w, w / a] : [h * a, h]; }
  function montada(f, clase, est) { return foto(f, clase + " entera").replace('<div class="', '<div style="' + est + '" class="'); }
  /** Una foto de una página con varias: en su sitio, y si no cabe sin mutilarse, más pequeña y centrada en él. */
  function enLugar(d, f, clase, t) {
    var q = lugar(d, t, clase); if (corte(f, q[0], q[1]) <= .04) return foto(f, clase);
    var sangra = t === "dos" && clase === "a", e = encajar(f, sangra ? 182 : q[0], sangra ? q[1] - 14 : q[1]), x = (q[0] - e[0]) / 2, y = sangra ? q[1] - e[1] : (q[1] - e[1]) / 2;
    return montada(f, clase, "width:" + e[0].toFixed(1) + "mm;height:" + e[1].toFixed(1) + "mm;margin:" + y.toFixed(1) + "mm " + x.toFixed(1) + "mm");
  }
  /** La página de una sola foto. La página se adapta a la foto: a sangre si su proporción llena bien la hoja; si no, montada y centrada, con la ficha debajo. */
  function sola(d, r, f, t, con, n) {
    var q = lugar(d, t), H = altoPag(d), fic = function (cls, est) { return con ? ficha(d, r, true, cls).replace('<div class="', '<div style="' + est + '" class="') : ""; }, a = f.w / f.h, mm = function (v) { return v.toFixed(1) + "mm"; };
    if (corte(f, q[0], q[1]) <= .02) return t === "una-v" ? pag("una-v", foto(f, "alto") + (con ? ficha(d, r, true) : ""), n % 2 ? "der" : "izq") : t === "marco" ? pag("marco", foto(f, "enmarcada") + (con ? ficha(d, r, true, "centro") : "")) : pag("una", foto(f, "ancha") + (con ? ficha(d, r, true) : ""));
    var pide = con ? 21 + (String(r.titulo || "").length > 34 ? 9 : 0) + (r.nota ? 6 + Math.min(7, Math.ceil(r.nota.length / 52)) * 7.4 : 0) : 0, h = 210 / a, w = H * a;
    if (t === "una" && h >= H * .5 && h <= H - (con ? pide + 22 : 0)) return pag("una", foto(f, "ancha").replace('<div class="', '<div style="height:' + mm(h) + '" class="') + fic("", "top:" + mm(h + 11)));
    if (t === "una-v" && w >= 90 && w <= 140) return pag("una-v", foto(f, "alto").replace('<div class="', '<div style="width:' + mm(w) + '" class="') + fic("", "width:" + mm(Math.min(62, 210 - w - 24))), n % 2 ? "der" : "izq");
    var e = encajar(f, 178, Math.max(80, H - 34 - (pide ? pide + 8 : 0))), y = Math.max(14, (H - e[1] - (pide ? pide + 8 : 0)) / 2 - 2);
    return pag("entera", montada(f, "sola", "width:" + mm(e[0]) + ";height:" + mm(e[1]) + ";left:" + mm((210 - e[0]) / 2) + ";top:" + mm(y)) + fic("centro", "top:" + mm(y + e[1] + 8)));
  }
  /** Las fotos de las publicaciones llegan sin medidas en los teléfonos: se toman antes de armar. */
  function medir(d) {
    var fs = []; (d.recuerdos || []).forEach(function (r) { (r.fotos || []).forEach(function (f) { if (!f.w || !f.h) fs.push(f); }); });
    return Promise.all(fs.map(function (f) { return new Promise(function (ok) { var i = new Image(), t = setTimeout(ok, 8000); i.onload = function () { f.w = i.naturalWidth; f.h = i.naturalHeight; clearTimeout(t); ok(); }; i.onerror = function () { clearTimeout(t); ok(); }; i.src = f.src; }); })).then(function () { return d; });
  }
  function paginasRecuerdoBase(d, r, n) {
    var fs = r.fotos || [], out = [], cab = '<p class="pie">' + pie(d, r) + "</p>";
    if (r.pg && r.pg.length) return paginasManuales(d, r, n, fs);
    if (!fs.length) { if (r.titulo || r.nota) out.push(pag("cita", '<div class="cita-c"><p class="cita-t' + aMano(r.nota || r.titulo) + '">' + esc(r.nota || r.titulo) + '</p><p class="meta">' + pie(d, r) + "</p></div>")); return out; }
    var buena = function (f) { return Math.max(f.w || 0, f.h || 0) >= 1650; };
    var vertical = function (f) { return (f.h || 0) > (f.w || 0) * 1.05; };
    if (r.ly === "LADO") { fs.forEach(function (f, k) { out.push(sola(d, r, f, "una-v", !k, n + k)); }); return out; }
    if (r.ly === "MARCO") { fs.forEach(function (f, k) { out.push(sola(d, r, f, "marco", !k, n + k)); }); return out; }
    if (r.ly === "MOSAICO") {
      for (var m = 0; m < fs.length; m += 4) {
        var gm = fs.slice(m, m + 4);
        if (gm.length === 1) { out.push(sola(d, r, gm[0], "una", !m, n + m)); continue; }
        out.push(pag(gm.length === 4 ? "cuatro" : gm.length === 3 ? "tres" : gm.length === 2 ? "dos" : "una",
          gm.length === 4 ? (m ? "" : ficha(d, r, true, "arriba")) + gm.map(function (f, k) { return enLugar(d, f, "c" + k, m ? "cuatro-s" : "cuatro"); }).join("")
          : gm.length === 3 ? (m ? "" : ficha(d, r, true, "arriba")) + enLugar(d, gm[0], "a", "tres") + enLugar(d, gm[1], "b", "tres") + enLugar(d, gm[2], "c", "tres")
          : gm.length === 2 ? enLugar(d, gm[0], "a", "dos") + enLugar(d, gm[1], "b", "dos") + (m ? "" : ficha(d, r, true))
          : foto(gm[0], "ancha") + (m ? "" : ficha(d, r, true)), gm.length === 4 && m ? "sin-ficha" : ""));
      }
      return out;
    }
    if (r.ly === "COMPLETA" || r.ly === "UNA") {
      fs.forEach(function (f, k) {
        out.push(r.ly === "COMPLETA"
          ? pag("completa", foto(f, "sangre") + (k ? "" : '<div class="pie-sobre">' + pie(d, r) + "</div>"))
          : sola(d, r, f, vertical(f) ? "una-v" : "una", !k, n + k));
      });
      if (r.ly === "COMPLETA" && r.nota) out.push(pag("cita", '<div class="cita-c"><p class="cita-t' + aMano(r.nota) + '">' + esc(r.nota) + '</p><p class="meta">' + pie(d, r) + "</p></div>"));
      return out;
    }
    if (fs.length === 1) {
      var f1 = fs[0];
      if (buena(f1) && n % 3 === 0 && !r.nota && corte(f1, 210, altoPag(d)) <= .08) out.push(pag("completa", foto(f1, "sangre") + '<div class="pie-sobre"><b>' + esc(r.titulo || ocasion(d, r) || fecha(d, r.fecha, true)) + "</b><span>" + esc([r.titulo || ocasion(d, r) ? rango(d, r) : "", r.lugar].filter(Boolean).join(", ")) + "</span></div>"));
      else out.push(sola(d, r, f1, vertical(f1) ? "una-v" : "una", true, n));
      return out;
    }
    if (fs.length === 2) { out.push(pag("dos", enLugar(d, fs[0], "a", "dos") + enLugar(d, fs[1], "b", "dos") + ficha(d, r, true))); return out; }
    if (fs.length === 3) { out.push(pag("tres", ficha(d, r, true, "arriba") + enLugar(d, fs[0], "a", "tres") + enLugar(d, fs[1], "b", "tres") + enLugar(d, fs[2], "c", "tres"))); return out; }
    for (var i = 0; i < fs.length; i += 4) {
      var g = fs.slice(i, i + 4);
      if (g.length < 4 && i > 0) { var resto = { fotos: g, fecha: r.fecha }; out = out.concat(paginasRecuerdoBase(d, resto, 1)); break; }
      out.push(pag("cuatro", (i === 0 ? ficha(d, r, true, "arriba") : "") + g.map(function (f, k) { return enLugar(d, f, "c" + k, i ? "cuatro-s" : "cuatro"); }).join(""), i === 0 ? "" : "sin-ficha"));
    }
    return out;
  }

  /* ---------- Una Expedición: la ruta de sus campamentos y sus datos ---------- */
  function aperturaViaje(d, nombre, rs, cinta) {
    var lugares = [], fotos = 0, ini = rs[0].fecha, fin = rs[0].fin || rs[0].fecha;
    rs.forEach(function (r) { if (r.lugar && lugares.indexOf(r.lugar) < 0) lugares.push(r.lugar); fotos += (r.fotos || []).length; if (r.fecha < ini) ini = r.fecha; var f = r.fin || r.fecha; if (f > fin) fin = f; });
    var pts = lugares.length ? lugares : [nombre], n = pts.length, camino = "", marcas = "";
    pts.forEach(function (l, i) {
      var t = n === 1 ? 0.5 : i / (n - 1), x = 24 + t * 152, y = 150 - t * 96 + (i % 2 ? 14 : -6);
      camino += (i ? " L" : "M") + x.toFixed(1) + " " + y.toFixed(1);
      marcas += '<circle cx="' + x.toFixed(1) + '" cy="' + y.toFixed(1) + '" r="' + (i === n - 1 ? 4.5 : 3.2) + '" fill="' + (i === n - 1 ? "var(--lacre)" : "var(--oro)") + '"/><text x="' + x.toFixed(1) + '" y="' + (y + (i % 2 ? 14 : -9)).toFixed(1) + '" text-anchor="middle">' + esc(l) + "</text>";
    });
    var portada = (rs.filter(function (r) { return (r.fotos || []).length; })[0] || {}).fotos;
    return pag("viaje", '<p class="cinta">' + esc(cinta || txt(d, "expedicion", "Expedición")) + '</p><h2>' + esc(nombre) + '</h2><p class="pie">' + esc(fecha(d, ini) + (fin !== ini ? " – " + fecha(d, fin, true) : "")) + "</p>" +
      '<svg class="ruta" viewBox="0 0 200 190" aria-hidden="true"><path d="' + camino + '" fill="none" stroke="var(--lacre)" stroke-width="1.6" stroke-dasharray="3 4" stroke-linecap="round"/>' + marcas + "</svg>" +
      '<div class="datos"><div><b>' + (cinta ? rs.length : dias(ini, fin)) + "</b><span>" + esc(cinta ? txt(d, "recuerdos", "recuerdos") : txt(d, "dias", "días")) + "</span></div><div><b>" + lugares.length + "</b><span>" + esc(txt(d, "lugares", "lugares")) + "</span></div><div><b>" + fotos + "</b><span>" + esc(txt(d, "fotos", "fotos")) + "</span></div></div>" +
      (portada ? foto(portada[0], "viaje-ft") : ""));
  }

  /** Por fecha y, si la persona los acomodó a mano, en su orden. Lo que no está en su orden (algo nuevo) entra junto a lo de su misma fecha. */
  function ordenar(items, orden, fechaDe) {
    var base = items.slice().sort(function (a, b) { var x = fechaDe(a), y = fechaDe(b); return x < y ? -1 : x > y ? 1 : 0; });
    if (!orden || !orden.length) return base;
    var pos = {}; orden.forEach(function (id, i) { pos[id] = i; });
    var dentro = base.filter(function (x) { return pos[x.id] != null; }).sort(function (a, b) { return pos[a.id] - pos[b.id]; });
    base.forEach(function (x) {
      if (pos[x.id] != null) return;
      var i = 0; for (var j = dentro.length - 1; j >= 0; j--) if (fechaDe(dentro[j]) <= fechaDe(x)) { i = j + 1; break; }
      dentro.splice(i, 0, x);
    });
    return dentro;
  }

  /** Todas las páginas, en orden (con pareja: el total siempre es par, como un libro). */
  function paginas(d) {
    var rs = ordenar(d.recuerdos || [], d.orden, function (r) { return r.fecha; });
    var nFotos = 0, viajes = {}, nViajes = 0;
    rs.forEach(function (r) { nFotos += (r.fotos || []).length; if (r.viaje) { if (!viajes[r.viaje]) { viajes[r.viaje] = []; nViajes++; } viajes[r.viaje].push(r); } });
    var out = [];
    out.push(d.portadaFoto
      ? pag("portada", foto(d.portadaFoto, "tapa") + '<div class="banda">' + MARCA + '<h1>' + esc(d.titulo) + "</h1>" + (d.subtitulo ? '<p class="sub">' + esc(d.subtitulo) + "</p>" : "") + "</div>", "con-foto")
      : pag("portada", MONTANA + '<h1>' + esc(d.titulo) + "</h1>" + (d.subtitulo ? '<p class="sub">' + esc(d.subtitulo) + "</p>" : "")));
    out.push(pag("apertura", '<p class="anio">' + esc(d.subtitulo || "") + '</p><i class="filete"></i>' + (d.frase ? '<p class="frase">' + esc(d.frase) + "</p>" : "") +
      '<p class="cuenta">' + [rs.length + " " + txt(d, "recuerdos", "recuerdos"), nViajes ? nViajes + " " + txt(d, nViajes === 1 ? "viaje" : "viajes", nViajes === 1 ? "viaje" : "viajes") : "", nFotos + " " + txt(d, "fotos", "fotos")].filter(Boolean).map(esc).join(" · ") + "</p>"));
    var todos = rs.filter(function (r) { return r.lugar; }).map(function (r) { return r.lugar; }).filter(function (l, i, a) { return a.indexOf(l) === i; });
    if (!d.soloViaje && todos.length >= 2) out.push(aperturaViaje(d, txt(d, "anioLugares", "Tu año en lugares"), rs, txt(d, "resumen", "Resumen")));
    var hechos = {}, n = 0;
    rs.forEach(function (r) {
      if (r.viaje) {
        if (hechos[r.viaje]) return; hechos[r.viaje] = 1;
        out.push(aperturaViaje(d, r.viaje, viajes[r.viaje]));
        viajes[r.viaje].forEach(function (x) { out = out.concat(paginasRecuerdo(d, x, n++)); });
      } else out = out.concat(paginasRecuerdo(d, r, n++));
    });
    if (d.carta) out.push(pag("carta", '<div class="carta-c"><p class="carta-t">' + esc(d.carta).replace(/\n/g, "<br>") + "</p>" + (d.firma ? '<p class="firma">' + esc(d.firma) + "</p>" : "") + "</div>" + MARCA));
    if ((out.length + 1) % 2) { var am = String(txt(d, "aMano", "Para escribir a mano")); out.push(pag("blanca", '<p class="mano">' + esc(am) + "</p>", am.length > 30 || am.indexOf("\n") >= 0 ? "escrita" : "")); }
    out.forEach(function (p, i) {
      if (!/^(una|una-v|entera|marco|dos|tres|cuatro|cita|viaje|carta|blanca)$/.test(p.tipo)) return;
      // El número va en la esquina exterior; en la foto vertical, del lado del texto
      var lado = p.tipo === "una-v" ? (p.html.indexOf("pg-una-v izq") >= 0 ? "der" : "izq") : (i % 2 ? "izq" : "der");
      p.html = p.html.replace(/<\/section>$/, '<span class="folio ' + lado + '">' + (i + 1) + "</span></section>");
    });
    out.push(pag("contra", (d.logo ? '<img class="logo-sr" src="' + esc(d.logo) + '" alt="SuRoute">' : MARCA) + '<p class="lema">' + esc(txt(d, "lema", "Tu vida es la montaña. Cada día es un paso.")) + '</p><p class="marca">' + esc(d.logo ? txt(d, "metodo", "Método Ruta a la Cima") : txt(d, "marca", "SuRoute · Ruta a la Cima")) + "</p>"));
    return nombrar(d, out);
  }

  /** Las fotos que se verán suaves al imprimir, con la página donde quedan. */
  function calidad(d) {
    var v = formato(d) === "VERTICAL", avisos = [], mm = { completa: v ? 280 : 210, una: 210, entera: 178, marco: v ? 180 : 162, "una-v": v ? 280 : 210, dos: 210, tres: 182, cuatro: v ? 110 : 90, viaje: v ? 280 : 210 };
    paginas(d).forEach(function (p, i) {
      var srcs = p.html.match(/src="([^"]+)"/g) || [];
      srcs.forEach(function (s, k) {
        var src = s.slice(5, -1).replace(/&amp;/g, "&"), f = null;
        (d.recuerdos || []).some(function (r) { return (r.fotos || []).some(function (x) { if (x.src === src) { f = x; f._r = r; return true; } return false; }); });
        if (!f || !f.w) return;
        var lado = (mm[p.tipo] || 100) * (k > 0 && (p.tipo === "dos" || p.tipo === "tres") ? 0.48 : 1);
        var necesita = Math.round(lado / 25.4 * PPP_MIN);
        if (Math.max(f.w, f.h) < necesita) avisos.push({ pagina: i + 1, recuerdo: f._r.id, titulo: f._r.titulo || fecha(d, f._r.fecha), px: Math.max(f.w, f.h), necesita: necesita });
      });
    });
    return avisos;
  }

  /* ---------- Estilo: las identidades sobre una misma retícula editorial (márgenes de 14 mm, calles de 3 mm, fotos a sangre) ---------- */
  /* Los materiales de «Mi cuaderno» (assets/cuaderno): el cuero de la tapa, el papel y la letra elegida. El Álbum usa los mismos,
   * con el color de tapa del cuaderno de ese año. d.mat dice dónde están; en las apps, en la carpeta de al lado. */
  var TAPAS = ["burdeos", "azul", "verde", "grafito", "miel", "ciruela"], LETRAS = { pluma: 1.24, cursiva: .92, clara: 1.06, lapiz: 1.38, maquina: .92, marcador: .9, elegante: 1.3 },
    FAMILIA = { pluma: "Pluma SR", cursiva: "Cursiva SR", clara: "Clara SR", lapiz: "Lapiz SR", maquina: "Maquina SR", marcador: "Marcador SR", elegante: "Elegante SR" };
  /* La letra: la general (d.letra) y, en d.letras (JSON), la de un álbum («a:2026») o la de una sola página («p:a:2026:clave»). */
  function mapaLetras(d) { try { return JSON.parse(d.letras || "{}") || {}; } catch (e) { return {}; } }
  function letraPagina(d, m, clave) { var l = m["p:a:" + d.alc + ":" + clave] || m["a:" + d.alc]; return l === "imprenta" || LETRAS[l] ? l : ""; }
  /** A cada página su nombre (el recuerdo, o su tipo) y, si se eligió, su letra. */
  function nombrar(d, out) {
    var m = mapaLetras(d), n = {}, hj = {}; try { hj = JSON.parse(d.hojas || "{}") || {}; } catch (e) { hj = {}; }
    out.forEach(function (p) { var r = /^<section data-r="([^"]*)"/.exec(p.html); n[p.tipo] = (n[p.tipo] || 0) + 1; p.clave = r && r[1] ? r[1] : p.tipo + n[p.tipo]; var l = letraPagina(d, m, p.clave);
      p.html = p.html.replace(/^<section /, '<section data-p="' + esc(p.clave) + '" '); if (l) p.html = p.html.replace('class="pg ', 'class="pg lt-' + l + " ");
      // El tipo de hoja, debajo de las fotos y los textos
      var h = hj["p:a:" + d.alc + ":" + p.clave] || hj["a:" + d.alc] || d.hoja; if (/^(rayas|puntos|cuadros)$/.test(h) && p.tipo !== "blanca") p.html = p.html.replace(/^(<section [^>]*>)/, '$1<i class="hoja-t hoja-' + h + '"></i>'); });
    return out;
  }
  function cssLetra(l, en) {
    var f = LETRAS[l], z = function (s, mm, lh) { return en + s + "{font-size:" + (mm * f).toFixed(2) + "mm" + (lh ? ";line-height:" + lh : "") + "}"; };
    return en + " .nota.mano," + en + " .cita-t.mano{font-family:'" + FAMILIA[l] + "','Roboto Serif','Titulo SR',Georgia,serif;font-style:normal;line-height:1.32}" + z(" .nota.mano", 4.7) + z(" .cita-t.mano", 8.4) + z(".pg-dos .nota.mano", 4.4).replace(en + ".pg-dos", en === ".alb" ? ".alb .pg-dos" : en + ".pg-dos") + z(" .ficha.arriba .nota.mano", 3.9, 1.24);
  }
  /** Con una letra propia, toda la página se escribe con ella: títulos, notas, carta, frase y lema. */
  function cssPagina(l) {
    var en = ".alb .pg.lt-" + l, t = [" h1", " h2", " .sub", " .tit", " .nota", " .cita-t", " .frase", " .lema", " .carta-t", " .firma", " .cinta", " .pie-sobre b", " .mano"].map(function (s) { return en + s; }).join(",");
    if (l === "imprenta") return t + "{font-family:'Roboto Serif','Titulo SR',Georgia,serif}";
    var f = LETRAS[l], z = function (s, mm) { return en + s + "{font-size:" + (mm * f).toFixed(2) + "mm}"; };
    return t + "{font-family:'" + FAMILIA[l] + "','Roboto Serif','Titulo SR',Georgia,serif;font-style:normal;letter-spacing:0}" + z(" h1", 9) + z(" h2", 9.4) + z(" .sub", 4.4) + z(" .tit", 7) + z(" .nota", 4.4) + z(" .cita-t", 7.4) + z(" .frase", 7) + z(" .lema", 6) + z(" .carta-t", 5.6) + z(" .firma", 5.6) + z(" .cinta", 3.4) + cssLetra(l, en);
  }
  function mat(d) { return d.mat || "../cuaderno/"; }
  function colorTapa(d) {
    if (TAPAS.indexOf(d.color) >= 0) return d.color;
    var alc = String(d.alc || ""), ts = String(d.tapas || "").split(","), de = function (k) { return ts.filter(function (x) { return x.split(":")[0] === k; })[0]; }, m = de(alc + "a") || de(alc), c = m && m.split(":")[1], n = /^\d{4}$/.test(alc) ? +alc - 2026 : alc.split("").reduce(function (s, x) { return s + x.charCodeAt(0); }, 0);
    return TAPAS.indexOf(c) >= 0 ? c : TAPAS[((n % 6) + 6) % 6];
  }
  function cssMateriales(d, pantalla) {
    var m = mat(d), l = d.letra === "imprenta" ? "" : LETRAS[d.letra] ? d.letra : "pluma", ls = mapaLetras(d), usa = {}, prop = {};
    Object.keys(ls).forEach(function (k) { if (k === "a:" + d.alc || k.indexOf("p:a:" + d.alc + ":") === 0) { if (LETRAS[ls[k]]) usa[ls[k]] = 1; if (LETRAS[ls[k]] || ls[k] === "imprenta") prop[ls[k]] = 1; } }); if (l) usa[l] = 1;
    return "@font-face{font-family:'Titulo SR';src:url(" + m + "titulo.woff2) format('woff2');font-display:swap}" + Object.keys(usa).map(function (k) { return "@font-face{font-family:'" + FAMILIA[k] + "';src:url(" + m + k + ".woff2) format('woff2');font-display:swap}"; }).join("") +
      (l ? cssLetra(l, ".alb") : "") + Object.keys(prop).map(cssPagina).join("") + (l ? ".alb .pg-blanca.escrita .mano{font-family:'" + FAMILIA[l] + "','Roboto Serif',Georgia,serif;font-size:" + (6 * LETRAS[l]).toFixed(2) + "mm}" : "") +
      (pantalla ? ".alb:not(.BLANCO) .pg:not(.BLANCO):not([class*=' fo-']){background-image:url(" + m + "papel.webp)!important;background-size:130mm!important;background-blend-mode:luminosity!important}.alb.EXPEDICION .pg:not(.ANTIGUO),.alb .pg.EXPEDICION{background-blend-mode:multiply!important}.rv-guarda{background:#EADFC9 url(" + m + "papel.webp) 0 0/130mm;background-blend-mode:multiply}.rv-cuero{background-image:url(" + m + "tapa-" + colorTapa(d) + ".webp)!important}" : "");
  }
  var CSS = [
    "@import url('https://fonts.googleapis.com/css2?family=Roboto+Serif:ital,opsz,wght@0,8..144,300..600;1,8..144,300..500&family=Roboto:wght@400;500&display=swap');",
    ".alb{--papel:#F5EFE3;--hoja-clara:#FBF7EE;--tinta:#2B2622;--suave:#6B5F52;--lacre:#8A2E1D;--oro:#C9973B;--filete:#C9B997;--monte:#7A8A7A;--sol:#E9D9A8;--ftbg:#E4DCCB;--serif:'Roboto Serif','Titulo SR',Georgia,serif;--sans:Roboto,'Helvetica Neue',Arial,sans-serif;--titulo:var(--serif);--radio:0;--marco:0}",
    ".alb.BLANCO{--papel:#FFFFFF;--hoja-clara:#F6F6F4;--tinta:#1E1E1E;--suave:#6E6E6E;--filete:#DADADA;--monte:#8A9A9A;--ftbg:#EEEEEE;--titulo:var(--sans)}",
    ".alb.PASTEL{--papel:#FBF3EE;--hoja-clara:#FFF9F5;--tinta:#5A4444;--suave:#8C7474;--lacre:#B76E6E;--oro:#D9A86C;--filete:#E6CFCB;--monte:#B9CDB8;--sol:#F3D9A4;--ftbg:#F1E2DC;--radio:5mm}",
    ".alb.EXPEDICION{--papel:#EADCC4;--hoja-clara:#F3E9D6;--tinta:#2E1E12;--suave:#6A513A;--lacre:#8A2E1D;--oro:#A9792C;--filete:#BFA27A;--monte:#8C7A5A;--ftbg:#D8C6A6;--marco:2.4mm}",
    ".alb.NAVIDAD{--papel:#F7F1E6;--hoja-clara:#FFFBF3;--tinta:#22312A;--suave:#5E6B60;--lacre:#9E2B25;--oro:#B8923A;--filete:#CDB98E;--monte:#2F5A44;--sol:#E8C873;--ftbg:#E6DDCB}",
    ".alb.GRADO{--papel:#F4F1EA;--hoja-clara:#FBF9F4;--tinta:#1C2541;--suave:#4F5874;--lacre:#1C2541;--oro:#B8923A;--filete:#C9B98F;--monte:#3A4A72;--sol:#D9B860;--ftbg:#E3DFD4}",
    ".alb.BEBE{--papel:#EEF5F3;--hoja-clara:#F8FCFB;--tinta:#3E5157;--suave:#71868B;--lacre:#7FA7B0;--oro:#E0B26A;--filete:#CFE1DD;--monte:#A9C9C0;--sol:#F2D48F;--ftbg:#DDEBE7;--radio:6mm}",
    ".alb.SANTANDER{--papel:#F3EBDD;--hoja-clara:#FBF6EC;--tinta:#3A2A1F;--suave:#7A5E48;--lacre:#A4472B;--oro:#B98A3E;--filete:#D2B897;--monte:#6E8B5E;--sol:#E6C07A;--ftbg:#E4D6BF}",
    ".alb.NAVIDAD .pg-portada::before,.alb.GRADO .pg-portada::before,.alb.BEBE .pg-portada::before,.alb.SANTANDER .pg-portada::before{content:'';position:absolute;left:50%;top:12mm;width:90mm;height:18mm;transform:translateX(-50%);background:center/contain no-repeat;z-index:1}",
    ".alb.NAVIDAD .pg-portada::before{background-image:url(\"data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 200 40'%3E%3Cg fill='%23B8923A'%3E%3Cpath d='M20 8l2 6 6 0-5 4 2 6-5-4-5 4 2-6-5-4 6 0z'/%3E%3Cpath d='M100 2l3 9 9 0-7 6 3 9-8-5-8 5 3-9-7-6 9 0z'/%3E%3Cpath d='M180 8l2 6 6 0-5 4 2 6-5-4-5 4 2-6-5-4 6 0z'/%3E%3C/g%3E%3Cg fill='none' stroke='%232F5A44' stroke-width='1.4' stroke-linecap='round'%3E%3Cpath d='M40 30 Q70 20 100 32 Q130 20 160 30'/%3E%3Cpath d='M55 26l-4-6M70 23l-3-7M85 26l-2-7M115 26l2-7M130 23l3-7M145 26l4-6'/%3E%3C/g%3E%3C/svg%3E\")}",
    ".alb.GRADO .pg-portada::before{background-image:url(\"data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 200 60'%3E%3Cg fill='none' stroke='%23B8923A' stroke-width='1.6' stroke-linecap='round'%3E%3Cpath d='M100 54 C70 50 52 34 46 10'/%3E%3Cpath d='M100 54 C130 50 148 34 154 10'/%3E%3C/g%3E%3Cg fill='%23B8923A'%3E%3Cellipse cx='52' cy='22' rx='3' ry='7' transform='rotate(-35 52 22)'/%3E%3Cellipse cx='60' cy='34' rx='3' ry='7' transform='rotate(-55 60 34)'/%3E%3Cellipse cx='74' cy='44' rx='3' ry='7' transform='rotate(-70 74 44)'/%3E%3Cellipse cx='148' cy='22' rx='3' ry='7' transform='rotate(35 148 22)'/%3E%3Cellipse cx='140' cy='34' rx='3' ry='7' transform='rotate(55 140 34)'/%3E%3Cellipse cx='126' cy='44' rx='3' ry='7' transform='rotate(70 126 44)'/%3E%3C/g%3E%3C/svg%3E\");height:26mm}",
    ".alb.BEBE .pg-portada::before{background-image:url(\"data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 200 50'%3E%3Cg fill='%23C4DCD6'%3E%3Cpath d='M30 38a10 10 0 0 1 4-19 13 13 0 0 1 24 3 8 8 0 0 1 2 16z'/%3E%3Cpath d='M140 30a8 8 0 0 1 3-15 11 11 0 0 1 20 3 7 7 0 0 1 2 12z'/%3E%3C/g%3E%3Ccircle cx='100' cy='18' r='7' fill='%23E9C46A'/%3E%3C/svg%3E\");height:22mm}",
    ".alb.SANTANDER .pg-portada::before{background-image:url(\"data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 200 40'%3E%3Cpath d='M0 30 L30 14 L48 24 L70 8 L96 26 L118 12 L140 28 L164 10 L200 30' fill='none' stroke='%23A4472B' stroke-width='1.6' stroke-linejoin='round'/%3E%3Cpath d='M0 36 Q50 30 100 36 T200 36' fill='none' stroke='%236E8B5E' stroke-width='1.4'/%3E%3C/svg%3E\")}",
    ".alb.SANTANDER .pg::after{content:'';position:absolute;left:0;right:0;bottom:0;height:3.4mm;background:url(\"data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 40 14'%3E%3Cpath d='M0 14 Q10 0 20 14 Q30 0 40 14' fill='none' stroke='%23A4472B' stroke-width='2'/%3E%3C/svg%3E\") left bottom/10mm 3.4mm repeat-x;opacity:.55;pointer-events:none}",
    ".alb.SANTANDER .pg-portada.con-foto::after,.alb.SANTANDER .pg-completa::after{display:none}",
    ".alb.NAVIDAD .pg-portada.con-foto::before,.alb.GRADO .pg-portada.con-foto::before,.alb.BEBE .pg-portada.con-foto::before,.alb.SANTANDER .pg-portada.con-foto::before{top:auto;bottom:47mm;width:60mm;height:12mm}",
    ".alb.NAVIDAD .pg-apertura::before,.alb.GRADO .pg-apertura::before{content:'';position:absolute;inset:7mm;border:.35mm solid var(--oro);pointer-events:none}",
    ".alb.GRADO .pg-portada h1,.alb.NAVIDAD .pg-portada h1{font-weight:400}",
    ".alb.BEBE .ft{border:1.4mm solid #FFFFFF;box-shadow:0 .4mm 1.4mm rgba(60,90,90,.15)}",
    ".alb.SANTANDER .ft{border:1.6mm solid #FBF6EC;box-shadow:0 .5mm 1.4mm rgba(80,50,30,.22)}",
    ".alb .pg{position:relative;width:210mm;height:var(--alto,210mm);box-sizing:border-box;overflow:hidden;background:var(--papel);color:var(--tinta);font-family:var(--serif);-webkit-print-color-adjust:exact;print-color-adjust:exact}",
    ".alb .pg{isolation:isolate}.alb .hoja-t{position:absolute;inset:0;z-index:-1;pointer-events:none;--h:color-mix(in srgb,var(--suave) 34%,transparent)}.alb .hoja-rayas{background:repeating-linear-gradient(transparent 0 9.7mm,var(--h) 9.7mm 10mm)}.alb .hoja-puntos{background:radial-gradient(circle at center,color-mix(in srgb,var(--suave) 62%,transparent) 0 .36mm,transparent .46mm) 0 0/7mm 7mm}.alb .hoja-cuadros{background:repeating-linear-gradient(transparent 0 6.7mm,var(--h) 6.7mm 7mm),repeating-linear-gradient(90deg,transparent 0 6.7mm,var(--h) 6.7mm 7mm)}",
    ".alb .ft{position:absolute;overflow:hidden;background:var(--ftbg);border-radius:var(--radio);box-sizing:border-box;border:var(--marco) solid #FBF8F1;box-shadow:0 .25mm .5mm rgba(50,34,18,.26),0 .7mm 1.9mm rgba(50,34,18,.16)}",
    ".alb .ft img{width:100%;height:100%;object-fit:cover;display:block}",
    ".alb .qr-sello{position:absolute;right:9mm;bottom:12mm;z-index:3;display:flex;align-items:center;gap:2mm;padding:1.6mm 2.4mm 1.6mm 1.6mm;background:rgba(255,255,255,.94);border-radius:1.6mm;box-shadow:0 .3mm 1.2mm rgba(0,0,0,.18)}.alb .qr-sello svg{width:17mm;height:17mm;display:block}.alb .qr-sello span{max-width:20mm;font-family:var(--sans);font-size:2.3mm;line-height:1.3;color:#3b3632}",
    ".alb .marca-sr{position:absolute;width:11mm;height:11mm}.alb .logo-sr{width:58mm;height:auto;margin-bottom:9mm}",
    
    ".alb .pg-portada{display:flex;flex-direction:column;align-items:center;justify-content:center;text-align:center;background:var(--papel)}",
    ".alb .pg-portada .medallon{width:112mm;height:112mm;margin-bottom:6mm}",
    ".alb .pg-portada h1{font-family:var(--titulo);font-weight:300;font-size:9.6mm;line-height:1.15;margin:0 18mm;letter-spacing:.01em}",
    ".alb .pg-portada .sub{font-family:var(--serif);font-style:italic;font-size:4.2mm;color:var(--suave);margin:3mm 0 0}",
    ".alb.BLANCO .pg-portada h1{font-weight:500;letter-spacing:-.01em}",
    ".alb .pg-portada.con-foto{justify-content:flex-end}.alb .pg-portada .tapa{left:0;top:0;width:210mm;height:150mm;border:0;border-radius:0}",
    ".alb .pg-portada .banda{position:relative;height:60mm;width:100%;display:flex;flex-direction:column;align-items:center;justify-content:center}.alb .pg-portada .banda .marca-sr{position:static;width:10mm;height:10mm;margin:0 0 1mm}.alb .pg-portada .banda h1{font-size:8.4mm;margin-top:2mm}",
    ".alb .pg-apertura{display:flex;flex-direction:column;align-items:center;justify-content:center;text-align:center;padding:0 26mm}",
    ".alb .pg-apertura .anio{font-family:var(--titulo);font-size:24mm;line-height:1;margin:0;color:var(--lacre);font-weight:300}",
    ".alb .filete{display:block;width:24mm;height:.4mm;background:var(--oro);margin:7mm 0}",
    ".alb .pg-apertura .frase{font-style:italic;font-size:6mm;line-height:1.4;margin:0 0 10mm}",
    ".alb .pg-apertura .cuenta{font-family:var(--sans);font-size:3.8mm;color:var(--suave);margin:0;letter-spacing:.04em}",
    ".alb .sangre{inset:0;border:0;border-radius:0;box-shadow:none}",
    ".alb .ficha{position:absolute;z-index:2}",
    ".alb .tit{font-family:var(--titulo);font-weight:400;font-size:7.6mm;line-height:1.14;margin:0;letter-spacing:-.005em;color:var(--tinta);text-wrap:balance}",
    ".alb .meta{font-family:var(--sans);font-size:3.5mm;line-height:1.4;color:var(--suave);margin:1.8mm 0 0;font-variant-numeric:tabular-nums}",
    ".alb .nota{font-family:var(--serif);font-style:italic;font-size:4.5mm;line-height:1.55;margin:5mm 0 0;color:var(--tinta);max-width:112mm;text-wrap:pretty}",
    ".alb .ficha .nota::before{content:'';display:block;width:9mm;height:.35mm;background:var(--oro);margin:0 0 4mm}",
    ".alb .pie{font-family:var(--sans);font-size:3.5mm;color:var(--suave);margin:0}",
    ".alb .folio{position:absolute;bottom:7.5mm;font-family:var(--sans);font-size:3mm;color:var(--suave);font-variant-numeric:tabular-nums;z-index:2}.alb .folio.der{right:14mm}.alb .folio.izq{left:14mm}",
    ".alb .pie-sobre{position:absolute;left:14mm;right:14mm;bottom:0;padding:30mm 0 12mm;color:#FFFDF7;background:linear-gradient(to top,rgba(20,14,8,.55),rgba(20,14,8,0));margin:0 -14mm;padding-left:14mm;padding-right:14mm}.alb .pie-sobre b{display:block;font-family:var(--titulo);font-weight:400;font-size:8mm;line-height:1.15}.alb .pie-sobre span{display:block;font-family:var(--sans);font-size:3.1mm;margin-top:1.6mm;opacity:.9}",
    ".alb .pg-una .ancha{left:0;top:0;width:210mm;height:136mm;border:0;border-radius:0}.alb .pg-una .ficha{left:16mm;right:16mm;top:147mm}.alb .pg-una .nota{margin-top:3.6mm}.alb .pg-una .ficha .nota::before{display:none}",
    ".alb .pg-una-v .alto{top:0;bottom:0;width:120mm;height:auto;border:0;border-radius:0}.alb .pg-una-v.izq .alto{left:0}.alb .pg-una-v.der .alto{right:0}",
    ".alb .pg-una-v .ficha{bottom:22mm;width:62mm}.alb .pg-una-v.izq .ficha{right:14mm}.alb .pg-una-v.der .ficha{left:14mm}.alb .pg-una-v .tit{font-size:7mm}",
    ".alb .pg-dos .a{left:0;top:0;width:210mm;height:118mm;border:0;border-radius:0}.alb .pg-dos .b{right:14mm;top:124mm;width:84mm;height:72mm}.alb .pg-dos .ficha{left:16mm;top:128mm;width:88mm}.alb .pg-dos .nota{font-size:4.1mm}",
    ".alb .ficha.arriba{left:14mm;right:14mm;top:14mm;display:grid;grid-template-columns:1fr 78mm;column-gap:8mm;align-items:end}.alb .ficha.arriba .meta{grid-column:1}.alb .ficha.arriba .nota{grid-column:2;grid-row:1/span 2;margin:0;font-size:3.7mm;line-height:1.5;display:-webkit-box;-webkit-line-clamp:4;-webkit-box-orient:vertical;overflow:hidden}.alb .ficha.arriba .nota::before{display:none}",
    ".alb .pg-tres .a{left:14mm;top:44mm;width:182mm;height:89mm}.alb .pg-tres .b{left:14mm;top:136mm;width:89.5mm;height:60mm}.alb .pg-tres .c{left:106.5mm;top:136mm;width:89.5mm;height:60mm}",
    ".alb .pg-cuatro .c0{left:14mm;top:44mm;width:89.5mm;height:74.5mm}.alb .pg-cuatro .c1{left:106.5mm;top:44mm;width:89.5mm;height:74.5mm}.alb .pg-cuatro .c2{left:14mm;top:121.5mm;width:89.5mm;height:74.5mm}.alb .pg-cuatro .c3{left:106.5mm;top:121.5mm;width:89.5mm;height:74.5mm}",
    ".alb .pg-cuatro.sin-ficha .c0,.alb .pg-cuatro.sin-ficha .c1{top:14mm;height:89.5mm}.alb .pg-cuatro.sin-ficha .c2,.alb .pg-cuatro.sin-ficha .c3{top:106.5mm;height:89.5mm}",
    ".alb.VERTICAL .pg-una .ancha{height:184mm}.alb.VERTICAL .pg-una .ficha{top:196mm}",
    ".alb.VERTICAL .pg-una-v .alto{width:132mm}.alb.VERTICAL .pg-una-v .ficha{width:52mm;bottom:26mm}",
    ".alb.VERTICAL .pg-dos .a{height:160mm}.alb.VERTICAL .pg-dos .b{top:166mm;height:100mm}.alb.VERTICAL .pg-dos .ficha{top:172mm}",
    ".alb.VERTICAL .pg-tres .a{height:128mm}.alb.VERTICAL .pg-tres .b,.alb.VERTICAL .pg-tres .c{top:175mm;height:91mm}",
    ".alb.VERTICAL .pg-cuatro .c0,.alb.VERTICAL .pg-cuatro .c1{height:109.5mm}.alb.VERTICAL .pg-cuatro .c2,.alb.VERTICAL .pg-cuatro .c3{top:156.5mm;height:109.5mm}",
    ".alb.VERTICAL .pg-cuatro.sin-ficha .c0,.alb.VERTICAL .pg-cuatro.sin-ficha .c1{top:14mm;height:124.5mm}.alb.VERTICAL .pg-cuatro.sin-ficha .c2,.alb.VERTICAL .pg-cuatro.sin-ficha .c3{top:141.5mm;height:124.5mm}",
    ".alb.EXPEDICION .pg-dos .b,.alb.EXPEDICION .pg-tres .ft,.alb.EXPEDICION .pg-cuatro .ft{box-shadow:0 .6mm 1.6mm rgba(60,40,20,.25)}.alb.EXPEDICION .pg-dos .b{transform:rotate(1.6deg)}.alb.EXPEDICION .pg-tres .b{transform:rotate(-1.2deg)}.alb.EXPEDICION .pg-tres .c{transform:rotate(1.4deg)}",
    ".alb .ft.entera{border:1.6mm solid #FFFDF8;border-radius:0;box-shadow:0 .3mm .7mm rgba(50,34,18,.3),0 1mm 3mm rgba(50,34,18,.2)}",
    ".alb .sangre,.alb .ancha,.alb .alto,.alb .pg-dos .a{--marco:0}",
    // Fondos, estilos de foto, fotos inclinadas, texto y adornos de las páginas armadas a mano
    ".alb .pg.fo-blanco{--papel:#FFFFFF}.alb .pg.fo-crema{--papel:#F6EEDC}.alb .pg.fo-kraft{--papel:#CDB38E;--suave:#5A4632;--tinta:#2E2116}.alb .pg.fo-salvia{--papel:#DCE3D3}.alb .pg.fo-cielo{--papel:#DCE7EE}.alb .pg.fo-rosa{--papel:#F4E1DC}",
    ".alb .pg.fo-noche{--papel:#22201E;--tinta:#F3ECDF;--suave:#C9BFAF;--ftbg:#3A3632}.alb .pg.fo-lacre{--papel:#7A2A1C;--tinta:#FBF3E6;--suave:#EBD6C8;--ftbg:#5E2015;--lacre:#F1D9A8}",
    ".alb .pg[class*=' fo-']{background:var(--papel);color:var(--tinta)}",
    ".alb .pg.es-borde .ft{border:2.6mm solid #FFFDF8;box-shadow:0 .4mm 1.6mm rgba(0,0,0,.16)}",
    ".alb .pg.es-polaroid .ft{border:2.8mm solid #FFFDF8;border-bottom-width:10mm;border-radius:.6mm;box-shadow:0 .6mm 2.2mm rgba(0,0,0,.2)}",
    ".alb .pg.es-redonda .ft{border-radius:6mm;border:0}",
    ".alb .pg.es-sombra .ft{border:0;box-shadow:0 1.2mm 3.6mm rgba(0,0,0,.28)}",
    ".alb .pg.es-esquinas .ft{border:1.6mm solid transparent}.alb .pg.es-esquinas .ft::after{content:'';position:absolute;inset:0;pointer-events:none;background:linear-gradient(135deg,var(--tinta) 0 50%,transparent 50%) 0 0/7mm 7mm no-repeat,linear-gradient(225deg,var(--tinta) 0 50%,transparent 50%) 100% 0/7mm 7mm no-repeat,linear-gradient(45deg,var(--tinta) 0 50%,transparent 50%) 0 100%/7mm 7mm no-repeat,linear-gradient(315deg,var(--tinta) 0 50%,transparent 50%) 100% 100%/7mm 7mm no-repeat;opacity:.86}",
    ".alb .pg.es-cinta .ft{overflow:visible;border:0}.alb .pg.es-cinta .ft img{border-radius:inherit}.alb .pg.es-cinta .ft::after{content:'';position:absolute;left:50%;top:-3mm;width:26mm;height:7.5mm;margin-left:-13mm;background:rgba(222,199,140,.78);rotate:-3deg;box-shadow:0 .2mm .6mm rgba(0,0,0,.12);z-index:2}",
    ".alb .pg.inc .ft:nth-of-type(odd){rotate:-1.8deg}.alb .pg.inc .ft:nth-of-type(even){rotate:1.5deg}.alb .pg.inc .ft.sangre{rotate:0deg}",
    ".alb .pg-tx{position:absolute;left:0;right:0;bottom:11mm;z-index:3;width:fit-content;max-width:150mm;margin:0 auto;padding:2.2mm 5mm;box-sizing:border-box;background:var(--papel);border-radius:1mm;box-shadow:0 .3mm 1.2mm rgba(0,0,0,.14);text-align:center;font-family:var(--serif);font-style:italic;font-size:4.3mm;line-height:1.45;color:var(--tinta);text-wrap:balance}",
    ".alb .pg-completa .pg-tx{top:14mm;bottom:auto}",
    ".alb .adorno{position:absolute;right:10mm;top:9mm;width:17mm;height:17mm;z-index:3;color:var(--tinta);opacity:.9;display:block}.alb .adorno svg{width:100%;height:100%;display:block}.alb .adorno .marca-sr{width:100%;height:100%}",
    ".alb .pg.tam .ft{scale:var(--t,1)}.alb .ficha.oculta{display:none}",
    ".alb .pg-seis .s0,.alb .pg-seis .s1{top:44mm}.alb .pg-seis .s2,.alb .pg-seis .s3{top:95mm}.alb .pg-seis .s4,.alb .pg-seis .s5{top:146mm}",
    ".alb .pg-seis .ft{width:89.5mm;height:48mm}.alb .pg-seis .s0,.alb .pg-seis .s2,.alb .pg-seis .s4{left:14mm}.alb .pg-seis .s1,.alb .pg-seis .s3,.alb .pg-seis .s5{left:106.5mm}.alb .pg-seis .s4.ult{width:182mm}",
    ".alb .pg-seis.sin-ficha .s0,.alb .pg-seis.sin-ficha .s1{top:14mm;height:59mm}.alb .pg-seis.sin-ficha .s2,.alb .pg-seis.sin-ficha .s3{top:76mm;height:59mm}.alb .pg-seis.sin-ficha .s4,.alb .pg-seis.sin-ficha .s5{top:138mm;height:59mm}",
    ".alb.VERTICAL .pg-seis .ft{height:71mm}.alb.VERTICAL .pg-seis .s2,.alb.VERTICAL .pg-seis .s3{top:118mm}.alb.VERTICAL .pg-seis .s4,.alb.VERTICAL .pg-seis .s5{top:192mm}",
    ".alb.VERTICAL .pg-seis.sin-ficha .ft{height:81mm}.alb.VERTICAL .pg-seis.sin-ficha .s2,.alb.VERTICAL .pg-seis.sin-ficha .s3{top:98mm}.alb.VERTICAL .pg-seis.sin-ficha .s4,.alb.VERTICAL .pg-seis.sin-ficha .s5{top:182mm}",
    ".alb .qr-sello.en-ficha{position:static;display:inline-flex;margin-top:5mm;box-shadow:none;border:.3mm solid var(--filete);background:#fff}",
    ".alb .ficha.arriba{grid-template-columns:1fr minmax(0,78mm) auto}.alb .ficha.arriba .qr-sello{grid-column:3;grid-row:1/span 2;margin:0;align-self:end}.alb .ficha.arriba .qr-sello svg{width:14mm;height:14mm}",
    ".alb .pg-carta{display:flex;flex-direction:column;justify-content:center;padding:0 30mm}.alb .carta-t{font-style:normal;font-size:5mm;line-height:1.75;text-wrap:pretty}.alb .firma{font-style:italic;text-align:right;font-size:4.8mm;margin:9mm 0 0}.alb .firma::before{content:'';display:inline-block;width:10mm;height:.35mm;background:var(--oro);vertical-align:middle;margin-right:3mm}",
    ".alb .pg-viaje .pie{margin-top:1mm}",
    ".alb .pg.ANTIGUO{--papel:#F5EFE3;--hoja-clara:#FBF7EE;--tinta:#2B2622;--suave:#6B5F52;--lacre:#8A2E1D;--oro:#C9973B;--filete:#C9B997;--monte:#7A8A7A;--sol:#E9D9A8;--ftbg:#E4DCCB;--serif:'Roboto Serif','Titulo SR',Georgia,serif;--sans:Roboto,'Helvetica Neue',Arial,sans-serif;--titulo:var(--serif);--radio:0;--marco:0;background:var(--papel);color:var(--tinta)}",
    ".alb .pg.BLANCO{--papel:#FFFFFF;--hoja-clara:#F6F6F4;--tinta:#1E1E1E;--suave:#6E6E6E;--filete:#DADADA;--monte:#8A9A9A;--ftbg:#EEEEEE;--titulo:var(--sans);background:var(--papel);color:var(--tinta)}",
    ".alb .pg.PASTEL{--papel:#FBF3EE;--hoja-clara:#FFF9F5;--tinta:#5A4444;--suave:#8C7474;--lacre:#B76E6E;--oro:#D9A86C;--filete:#E6CFCB;--monte:#B9CDB8;--sol:#F3D9A4;--ftbg:#F1E2DC;--radio:5mm;background:var(--papel);color:var(--tinta)}",
    ".alb .pg.EXPEDICION{--papel:#EADCC4;--hoja-clara:#F3E9D6;--tinta:#2E1E12;--suave:#6A513A;--lacre:#8A2E1D;--oro:#A9792C;--filete:#BFA27A;--monte:#8C7A5A;--ftbg:#D8C6A6;--marco:2.4mm;background:var(--papel);color:var(--tinta)}",
    ".alb .pg.NAVIDAD{--papel:#F7F1E6;--hoja-clara:#FFFBF3;--tinta:#22312A;--suave:#5E6B60;--lacre:#9E2B25;--oro:#B8923A;--filete:#CDB98E;--monte:#2F5A44;--sol:#E8C873;--ftbg:#E6DDCB;background:var(--papel);color:var(--tinta)}",
    ".alb .pg.GRADO{--papel:#F4F1EA;--hoja-clara:#FBF9F4;--tinta:#1C2541;--suave:#4F5874;--lacre:#1C2541;--oro:#B8923A;--filete:#C9B98F;--monte:#3A4A72;--sol:#D9B860;--ftbg:#E3DFD4;background:var(--papel);color:var(--tinta)}",
    ".alb .pg.BEBE{--papel:#EEF5F3;--hoja-clara:#F8FCFB;--tinta:#3E5157;--suave:#71868B;--lacre:#7FA7B0;--oro:#E0B26A;--filete:#CFE1DD;--monte:#A9C9C0;--sol:#F2D48F;--ftbg:#DDEBE7;--radio:6mm;background:var(--papel);color:var(--tinta)}",
    ".alb .pg.SANTANDER{--papel:#F3EBDD;--hoja-clara:#FBF6EC;--tinta:#3A2A1F;--suave:#7A5E48;--lacre:#A4472B;--oro:#B98A3E;--filete:#D2B897;--monte:#6E8B5E;--sol:#E6C07A;--ftbg:#E4D6BF;background:var(--papel);color:var(--tinta)}",
    ".alb .pg-marco .enmarcada{left:24mm;top:20mm;width:162mm;height:132mm;border:2.4mm solid #FFFFFF;box-shadow:0 .5mm 1.8mm rgba(40,30,20,.18)}",
    ".alb .ficha.centro{left:24mm;right:24mm;top:162mm;text-align:center}.alb .ficha.centro .nota{margin-left:auto;margin-right:auto}.alb .ficha.centro .nota::before{margin-left:auto;margin-right:auto}",
    ".alb.VERTICAL .pg-marco .enmarcada{height:196mm}.alb.VERTICAL .ficha.centro{top:228mm}",
    ".alb .pg-cita{display:flex;align-items:center;justify-content:center;padding:0 30mm;text-align:center}.alb .cita-t{font-style:italic;font-size:7.4mm;line-height:1.4;margin:0 0 8mm}",
    ".alb .pg-viaje{padding:16mm 18mm}.alb .pg-viaje .cinta{font-family:var(--sans);font-size:3.2mm;font-weight:500;color:var(--lacre);margin:0 0 2mm}",
    ".alb .pg-viaje h2{font-family:var(--titulo);font-weight:400;font-size:10mm;margin:0 0 2mm;line-height:1.1}",
    ".alb .pg-viaje{padding:16mm 0 0 16mm}.alb .pg-viaje>.cinta,.alb .pg-viaje>h2,.alb .pg-viaje>.pie{max-width:88mm}",
    ".alb .pg-viaje .viaje-ft{right:0;top:0;bottom:0;width:92mm;height:auto;border:0;border-radius:0;transform:none;box-shadow:none}",
    ".alb .pg-viaje .ruta{position:absolute;left:10mm;top:58mm;width:96mm;height:92mm;font-family:var(--sans);font-size:6px;fill:var(--suave)}",
    ".alb .pg-viaje .datos{position:absolute;left:16mm;width:88mm;bottom:20mm;display:grid;grid-template-columns:repeat(3,1fr);border-top:.3mm solid var(--filete);padding-top:5mm}",
    ".alb.VERTICAL .pg-viaje .ruta{top:66mm;height:140mm}.alb.VERTICAL .pg-viaje .viaje-ft{width:96mm}",
    ".alb .pg-viaje .folio.der{right:auto;left:100mm}",
    ".alb .pg-viaje .datos b{display:block;font-family:var(--titulo);font-weight:400;font-size:9mm;color:var(--lacre);font-variant-numeric:tabular-nums}.alb .pg-viaje .datos span{font-family:var(--sans);font-size:3mm;color:var(--suave)}",
    ".alb .carta-t{margin:0}.alb .pg-carta .marca-sr{right:24mm;bottom:22mm}",
    ".alb.VERTICAL{--alto:280mm}",
    ".alb.SANTANDER .pg-blanca::after,.alb .pg-blanca.SANTANDER::after{left:24mm;right:24mm;top:34mm;bottom:24mm;height:auto;opacity:1;background:repeating-linear-gradient(to bottom,transparent 0,transparent 11.6mm,var(--filete) 11.6mm,var(--filete) 12mm)}",
    ".alb.VERTICAL .pg-portada .tapa{height:205mm}.alb.VERTICAL .pg-portada .banda{height:75mm}.alb.VERTICAL .pg-portada .medallon{width:120mm;height:120mm}",
    ".alb .pg-blanca .mano{position:absolute;left:24mm;top:22mm;font-family:var(--sans);font-size:3mm;color:var(--suave);margin:0}",
    ".alb .pg-blanca.escrita .mano{right:24mm;top:33.4mm;bottom:22mm;overflow:hidden;white-space:pre-wrap;font-family:var(--serif);font-size:5.4mm;line-height:12mm;color:var(--tinta)}",
    ".alb .pg-blanca::after{content:'';position:absolute;left:24mm;right:24mm;top:34mm;bottom:24mm;background:repeating-linear-gradient(to bottom,transparent 0,transparent 11.6mm,var(--filete) 11.6mm,var(--filete) 12mm)}",
    ".alb .pg-contra{display:flex;flex-direction:column;align-items:center;justify-content:center;text-align:center}.alb .pg-contra .marca-sr{position:static;width:16mm;height:16mm;margin-bottom:8mm}",
    ".alb .pg-contra .lema{font-style:italic;font-size:4.8mm;margin:0 30mm 4mm}.alb .pg-contra .marca{font-family:var(--sans);font-size:3mm;letter-spacing:.12em;color:var(--suave);margin:0}"
  ].join("\n");

  /* El editor de la vista previa: todas las páginas a la vista, en miniatura; tocar una la elige para editarla */
  var CSS_EDITOR = "html,body{margin:0;background:#D3D9D9}@media (prefers-color-scheme:dark){html,body{background:#1B2125}}" +
    ".alb{display:flex;flex-wrap:wrap;gap:22px 16px;padding:16px;justify-content:center;align-content:flex-start}" +
    ".ed-c{display:grid;gap:6px;justify-items:center;cursor:pointer;-webkit-tap-highlight-color:transparent}" +
    ".ed-c .pg{zoom:var(--z,.36);border-radius:0 1.2mm 1.2mm 0;box-shadow:0 .8mm 1.6mm rgba(24,16,10,.26),0 4mm 9mm rgba(24,16,10,.2);outline:0 solid #8A2E1D;outline-offset:2mm;transition:outline-width .12s}" +
    ".ed-c.sel .pg{outline-width:3mm}.ed-n{font:500 12px/1 Roboto,Arial,sans-serif;color:#3F4A4E}@media (prefers-color-scheme:dark){.ed-n{color:#C9BBA8}}.ed-c.sel .ed-n{color:#8A2E1D;font-weight:700}" +
    "@media (hover:hover){.ed-c:hover .pg{outline-width:1.2mm}}";
  function guionEditor() {
    return "(function(){var cs=[].slice.call(document.querySelectorAll('.ed-c'));" +
      "function avisar(m){try{parent.postMessage(m,'*')}catch(e){}try{window.AlbumApp&&AlbumApp.pagina(JSON.stringify(m))}catch(e){}try{webkit.messageHandlers.album.postMessage(m)}catch(e){}}" +
      "function elegir(i,ver){cs.forEach(function(c,k){c.classList.toggle('sel',k===i)});if(ver&&cs[i])cs[i].scrollIntoView({block:'center'})}" +
      "cs.forEach(function(c,i){c.addEventListener('click',function(){elegir(i);var p=c.querySelector('.pg'),t=(p.className.match(/pg-([a-z-]+)/)||[])[1]||'';avisar({alb:'pagina',i:i,r:p.getAttribute('data-r')||'',k:+(p.getAttribute('data-k')||0),tipo:t})})});" +
      "window.elegirPagina=function(i){elegir(i,true)};window.addEventListener('message',function(e){if(e.data&&e.data.alb==='elegir')elegir(e.data.i,true)});" +
      "function z(){var w=window.innerWidth,n=w<520?2:w<900?3:4,mm=3.7795;var pw=210*mm;document.documentElement.style.setProperty('--z',Math.min(.5,(w-16*2-16*(n-1)-2)/n/pw))}z();window.addEventListener('resize',z)})();";
  }
  var CSS_IMPRIMIR = "html,body{margin:0;padding:0;background:#fff}.alb .pg{page-break-after:always;break-after:page}.alb .pg:last-child{page-break-after:auto;break-after:auto}";
  var CSS_REVISTA = [
    "html,body{margin:0;height:100%;overflow:hidden;font-family:Roboto,Arial,sans-serif}",
    ".rv{--mesa:#DFE3E2;--mesa2:#BFC7C8;--sobre:#1D2427;background:radial-gradient(90% 80% at 38% 26%,var(--mesa),var(--mesa2));position:fixed;inset:0;display:flex;flex-direction:column}",
    ".rv-escena{flex:1;display:flex;align-items:center;justify-content:center;min-height:0;padding-top:calc(56px + env(safe-area-inset-top))}",
    ".rv-escena{touch-action:none;user-select:none;-webkit-user-select:none}.rv-libro.una .meta,.rv-libro.una .pie,.rv-libro.una .cuenta{font-size:5mm}.rv-libro.una .folio{font-size:4.4mm}.rv-libro.una .pg-portada .sub{font-size:6mm}.rv-escena img{-webkit-user-drag:none;pointer-events:none}",
    ".rv-libro{position:relative;flex:none;transform-origin:center}.rv-hojas{position:absolute;inset:0}.una .rv-hojas:not(.rig){overflow:hidden}",
    "@media (prefers-color-scheme:dark){.rv:not(.dia){--mesa:#242B30;--mesa2:#0C1013;--sobre:#E8EDEF}}.rv.noche{--mesa:#242B30;--mesa2:#0C1013;--sobre:#E8EDEF}",
    ".rv-base{position:absolute;top:-10px;bottom:-10px;background:#5A2418 center/900px;box-shadow:0 5px 8px rgba(24,16,10,.34),0 26px 50px rgba(24,16,10,.30),0 70px 110px rgba(24,16,10,.18)}.rv-base.i{border-radius:12px 0 0 12px}.rv-base.d{border-radius:0 12px 12px 0}.rv-canto{position:absolute;top:3px;bottom:2px;background:repeating-linear-gradient(90deg,#EDE3CF 0 1px,#CDBFA4 1px 2.4px)}.rv-canto.i{right:100%;border-radius:3px 0 0 3px}.rv-canto.d{left:100%;border-radius:0 3px 3px 0}",
    ".rv-tapa{position:absolute;inset:-10px -10px -10px 0;border-radius:4px 12px 12px 4px;background:#5A2418 0 38%/100% auto;color:#CFA76B;text-align:center;font-family:'Roboto Serif','Titulo SR',Georgia,serif;box-shadow:inset 0 0 0 1px rgba(255,220,190,.07),inset -4px -4px 12px rgba(20,8,4,.4);text-shadow:0 -1px 1px rgba(30,8,2,.75),0 1px 0 rgba(255,214,170,.16)}.VERTICAL .rv-tapa{background-size:100% 100%}.rv-tapa.atras{inset:-10px 0 -10px -10px;border-radius:12px 4px 4px 12px;background-size:230% auto!important;background-position:70% 100%!important}.rv-tapa b{position:absolute;left:11%;right:9%;bottom:19%;font-weight:400;font-size:46px;line-height:1.18;text-wrap:balance;overflow-wrap:anywhere}.rv-tapa span{position:absolute;left:11%;right:9%;bottom:10.5%;font-size:32px}.rv-tapa.miel{color:#4E2A0E;text-shadow:0 1px 0 rgba(255,232,196,.4)}.rv-guarda{position:absolute;inset:0}",
    ".rv-aire.rig{perspective:3400px}.rv-aire.rig .rv-act,.rv-aire.rig .rv-vue{backface-visibility:hidden;-webkit-backface-visibility:hidden}.rv-aire.rig .rv-som,.rv-aire.rig .rv-luz{display:none}",
    ".rv-libro .hj{position:absolute;top:0;width:793.7px;height:100%;overflow:hidden}.rv-libro .hj.de{border-radius:0 7px 7px 0}.rv-libro .hj.iz{border-radius:7px 0 0 7px}.rv-libro .hj.dura{overflow:visible}",
    ".rv-libro .hj::after{content:'';position:absolute;inset:0;pointer-events:none}.rv-libro .iz::after{background:linear-gradient(270deg,rgba(30,20,12,.34),rgba(30,20,12,.11) 3%,rgba(30,20,12,.03) 9%,rgba(255,255,255,.08) 16%,transparent 32%)}.rv-libro .de::after{background:linear-gradient(90deg,rgba(30,20,12,.36),rgba(30,20,12,.12) 3%,rgba(30,20,12,.03) 9%,rgba(255,255,255,.08) 16%,transparent 32%)}.rv-libro .nada::after,.rv-libro .dura::after{display:none}.rv-libro .reves{background:#F3EDE0}",
    ".rv-aire,.rv-c{position:absolute;inset:0;pointer-events:none}.rv-aire{display:none}.rv-aire.si{display:block}.rv-vue{transform-origin:0 0}.rv-tira{position:absolute;transform-origin:0 50%}",
    ".rv-som .rv-tira{background:linear-gradient(90deg,rgba(30,20,10,.42),rgba(30,20,10,.14) 38%,transparent)}.rv-luz .rv-tira{background:linear-gradient(90deg,rgba(40,26,12,.32),rgba(255,255,255,.44) 14%,rgba(255,255,255,.10) 38%,transparent 62%,rgba(50,34,18,.10))}",
    ".rv-barra{display:flex;align-items:center;justify-content:center;gap:14px;padding:10px 16px calc(12px + env(safe-area-inset-bottom));color:var(--sobre);font-size:14px}",
    ".rv-barra button{min-width:48px;min-height:48px;border-radius:24px;border:0;background:transparent;color:inherit;font-size:22px;cursor:pointer}",
    ".rv-barra button:disabled{opacity:.3;cursor:default}",
    ".rv-cuenta{min-width:150px;text-align:center;font-variant-numeric:tabular-nums}"
  ].join("\n");

  function cuerpo(d) { return paginas(d).map(function (p) { return p.html; }).join(""); }
  function claseDiseno(d) { return (DISENOS.indexOf(d.diseno) >= 0 ? d.diseno : "ANTIGUO") + " " + formato(d); }

  /**
   * El visor de revista: el álbum se hojea como un libro de verdad. Doble página en pantallas anchas (la portada y la
   * contraportada, solas) y una sola en el teléfono. La hoja se dobla siguiendo el dedo o el ratón, igual que en «Mi cuaderno»
   * (assets/cuaderno/cuaderno.js); también con las flechas y el teclado. Esta función viaja escrita dentro del documento.
   */
  function hojear(tx, W, H) {
    var q1 = function (s) { return document.querySelector(s); }, ps = [].slice.call(document.querySelectorAll(".alb .pg")), lib = q1(".rv-libro"), cu = q1(".rv-cuenta"), an = q1(".rv-ant"), si = q1(".rv-sig"), esc = q1(".rv-escena"), quieto = matchMedia("(prefers-reduced-motion:reduce)").matches;
    var capa = function (c, p) { var e = document.createElement("div"); e.className = c; p.appendChild(e); return e; };
    ps.forEach(function (p) { p.remove(); });
    // La tapa y la contratapa de cuero, y las guardas de papel: el Álbum es un libro completo, como «Mi cuaderno»
    var cosa = function (c, h) { var e = document.createElement("div"); e.className = c; e.innerHTML = h || ""; return e; }, tapa = cosa("rv-tapa rv-cuero " + tx.color, "<b></b><span></span>"), contra = cosa("rv-tapa atras rv-cuero"), gs = [0, 1, 2].map(function () { return cosa("rv-guarda"); }), N = ps.length;
    tapa.children[0].textContent = tx.tit; tapa.children[1].textContent = tx.sub; if (tx.tit.length > 34) tapa.children[0].style.fontSize = "34px";
    var conGuardas = [tapa, gs[0]].concat(ps, N % 2 ? [gs[1], gs[2]] : [gs[1]], contra), sinGuardas = [tapa].concat(ps, contra), num = new Map(ps.map(function (p, k) { return [p, k + 1]; })); ps = sinGuardas;
    var bi = capa("rv-base i rv-cuero", lib), bd = capa("rv-base d rv-cuero", lib), ci = capa("rv-canto i", lib), cd = capa("rv-canto d", lib), caja = capa("rv-hojas", lib);
    var izq = capa("hj", caja), der = capa("hj", caja), aire = capa("rv-aire", caja), act = capa("rv-c rv-act", aire), som = capa("rv-c rv-som", aire), vue = capa("rv-c rv-vue", aire), luz = capa("rv-c rv-luz", aire), actP = capa("hj", act), vueP = capa("hj", vue); capa("rv-tira", som); capa("rv-tira", luz);
    var i = 0, z = 1, dos, sx, a = null, toma = null;
    var hay = function (k) { return k >= 0 && k < ps.length ? ps[k] : null; };
    function meter(caja, p, lado) { caja.replaceChildren(); caja.className = "hj " + lado + (p ? /rv-tapa/.test(p.className) ? " dura" : "" : " nada"); if (p) caja.appendChild(p); }
    function total() { return dos ? Math.floor(ps.length / 2) + 1 : ps.length; }
    function correr(k) { return !dos ? 0 : k <= 0 ? -W / 2 : 2 * k - 1 >= ps.length - 1 && ps.length % 2 === 0 ? W / 2 : 0; }
    function poner(x) { lib.style.transform = "scale(" + z + ") translateX(" + x + "px)"; }
    function pintar() {
      var d = innerWidth >= 760 && innerWidth > innerHeight * 1.15; if (d !== dos) { var ya = dos === undefined ? tapa : [ps[dos ? 2 * i : i], ps[2 * i - 1]].filter(function (p) { return p && !/guarda/.test(p.className); })[0]; ps = d ? conGuardas : sinGuardas; i = Math.max(0, ps.indexOf(ya)); if (d) i = Math.floor((i + 1) / 2); dos = d; } i = Math.max(0, Math.min(i, total() - 1)); sx = dos ? W : 0;
      var an2 = dos ? 2 * W : W; z = Math.min((esc.clientWidth - (dos ? 72 : 34)) / an2, (esc.clientHeight - 44) / H);
      lib.style.width = an2 + "px"; lib.style.height = H + "px"; lib.style.margin = -(H - H * z) / 2 + "px " + -(an2 - an2 * z) / 2 + "px"; lib.classList.toggle("una", !dos); poner(correr(i));
      izq.style.left = "0"; der.style.left = sx + "px"; izq.style.display = dos ? "" : "none";
      if (dos) { meter(izq, hay(2 * i - 1), "iz"); meter(der, hay(2 * i), "de"); } else meter(der, ps[i], "de");
      var s = (dos ? [2 * i - 1, 2 * i] : [i]).map(function (k) { return num.get(hay(k)); }).filter(Boolean); cu.textContent = !s.length ? tx.tit : s.length > 1 ? tx.pags + " " + s[0] + "–" + s[1] + " " + tx.de + " " + N : tx.pag + " " + s[0] + " " + tx.de + " " + N;
      // La tapa se asoma alrededor de las hojas, y el grueso de cada lado dice cuánto falta
      var fin2 = i === total() - 1, v = i / Math.max(1, total() - 1); bi.style.cssText = "left:-10px;width:" + (W + 10) + "px;display:" + (dos && i ? "" : "none"); bd.style.cssText = "left:" + (dos ? W : -3) + "px;width:" + (W + (dos ? 10 : 13)) + "px;display:" + (dos && fin2 ? "none" : "");
      ci.style.cssText = "width:" + (dos && i && !fin2 ? 2 + 5 * v : 0) + "px"; cd.style.cssText = "width:" + (i && !fin2 ? 2 + 5 * (1 - v) : 0) + "px";
      an.disabled = i === 0; si.disabled = i === total() - 1;
    }
    function cortar(pol, n, k, s) { var o = []; pol.forEach(function (p, x) { var b = pol[(x + 1) % pol.length], fa = s * (p[0] * n[0] + p[1] * n[1] - k), fb = s * (b[0] * n[0] + b[1] * n[1] - k); if (fa >= 0) o.push(p); if ((fa >= 0) !== (fb >= 0)) { var t = fa / (fa - fb); o.push([p[0] + (b[0] - p[0]) * t, p[1] + (b[1] - p[1]) * t]); } }); return o; }
    function css(p) { return p.length < 3 ? "polygon(0 0,0 0,0 0)" : "polygon(" + p.map(function (q) { return q[0].toFixed(1) + "px " + q[1].toFixed(1) + "px"; }).join() + ")"; }
    /* El doblez es la línea justo en medio de la punta de la hoja (c) y el dedo (p); lo que queda del lado de la punta se refleja y muestra el revés. */
    function doblar() {
      var s = a.dir, q = a.q, cv = a.cv;
      // La tapa es dura: no se dobla, gira entera sobre el lomo
      if (a.rig) { var g0 = Math.max(0, Math.min(1, (W - q[0]) / (2 * W))); act.style.clipPath = vue.style.clipPath = "none"; vue.style.visibility = ""; act.style.transformOrigin = vue.style.transformOrigin = sx + "px 50%"; act.style.transform = "rotateY(" + -180 * g0 * s + "deg)"; vue.style.transform = "rotateY(" + 180 * (1 - g0) * s + "deg)"; if (dos) { var e0 = correr(i); poner(e0 + (correr(a.j) - e0) * g0); } return; }
      act.style.transform = ""; vue.style.transformOrigin = "0 0";
      [[cv, W], [H - cv, Math.hypot(W, H)]].forEach(function (y) { var du = q[0], dv = q[1] - y[0], r = Math.hypot(du, dv); if (r > y[1]) { q[0] = du * y[1] / r; q[1] = y[0] + dv * y[1] / r; } });
      var c = [sx + s * W, cv], p = [sx + s * q[0], q[1]], dx = p[0] - c[0], dy = p[1] - c[1], d = Math.hypot(dx, dy), si2 = d > 1; vue.style.visibility = som.style.visibility = luz.style.visibility = si2 ? "" : "hidden"; if (!si2) { act.style.clipPath = ""; return; }
      var n = [dx / d, dy / d], m = [(c[0] + p[0]) / 2, (c[1] + p[1]) / 2], k = m[0] * n[0] + m[1] * n[1], x2 = sx + s * W, hoja = [[sx, 0], [x2, 0], [x2, H], [sx, H]], alza = cortar(hoja, n, k, -1), cae = alza.map(function (y) { var e = 2 * (y[0] * n[0] + y[1] * n[1] - k); return [y[0] - e * n[0], y[1] - e * n[1]]; });
      act.style.clipPath = css(cortar(hoja, n, k, 1)); som.style.clipPath = css(alza); luz.style.clipPath = css(cae); vue.style.clipPath = css(alza.map(function (y) { return [2 * sx - y[0], y[1]]; }));
      var xx = 1 - 2 * n[0] * n[0], xy = -2 * n[0] * n[1], yy = 1 - 2 * n[1] * n[1]; vue.style.transform = "matrix(" + [-xx, -xy, xy, yy, xx * 2 * sx + 2 * k * n[0], xy * 2 * sx + 2 * k * n[1]].join() + ")";
      var av = (W - q[0]) / (2 * W), f = Math.min(1, d / (W * .2)) * Math.min(1, (1 - av) / .12), lg = 2 * (W + H), g = Math.atan2(n[1], n[0]), hondo = 1; cae.forEach(function (y) { hondo = Math.max(hondo, y[0] * n[0] + y[1] * n[1] - k); });
      [[luz, hondo, g], [som, Math.min(W * .4, d * .3 + W * .03), g + Math.PI]].forEach(function (y) { y[0].firstChild.style.cssText = "left:" + m[0] + "px;top:" + (m[1] - lg / 2) + "px;width:" + y[1] + "px;height:" + lg + "px;transform:rotate(" + y[2] + "rad)"; y[0].style.opacity = f; });
      if (dos) { var e = correr(i), w = correr(a.j); poner(e + (w - e) * av); }
    }
    function levantar(dir, cv) {
      var j = i + dir; if (a || j < 0 || j >= total()) return null; var fT = total() - 1; a = { rig: i === 0 || j === 0 || (dos && (i === fT || j === fT)), cv: cv, j: j, vuelve: !dos && dir < 0, dir: dos ? dir : 1 };
      if (dos) { a.q = [W, cv]; if (dir > 0) { meter(actP, hay(2 * i), "de"); meter(vueP, hay(2 * j - 1), "iz"); meter(der, hay(2 * j), "de"); } else { meter(actP, hay(2 * i - 1), "iz"); meter(vueP, hay(2 * j), "de"); meter(izq, hay(2 * j - 1), "iz"); } }
      else { a.q = [a.vuelve ? -W : W, cv]; if (a.vuelve) { meter(actP, ps[j], "de"); } else { meter(actP, ps[i], "de"); meter(der, ps[j], "de"); } meter(vueP, null, "iz"); vueP.className = "hj iz reves"; }
      actP.style.left = (a.dir > 0 ? sx : 0) + "px"; vueP.style.left = (a.dir > 0 ? sx - W : sx) + "px"; aire.classList.add("si"); aire.classList.toggle("rig", a.rig); caja.classList.toggle("rig", a.rig); if (a.rig) { ci.style.width = cd.style.width = 0; } doblar(); return a;
    }
    function soltar(pasa, ms, alto) {
      var de = a.q.slice(), fin = (a.vuelve ? !pasa : pasa) ? -W : W, sg = a.cv ? -1 : 1, t0 = performance.now();
      (function paso(t) { var e = quieto ? 1 : Math.min(1, Math.max(0, (t - t0) / ms)), s = e < .5 ? 2 * e * e : 1 - Math.pow(-2 * e + 2, 2) / 2; a.q = [de[0] + (fin - de[0]) * s, de[1] + (a.cv - de[1]) * s + sg * Math.sin(Math.PI * s) * H * alto]; doblar(); if (e < 1) return requestAnimationFrame(paso); aire.classList.remove("si"); if (pasa) i = a.j; a = null; pintar(); })(t0);
    }
    function ir(n) { if (levantar(n, H)) soltar(true, 800, .12); }
    an.onclick = function () { ir(-1); }; si.onclick = function () { ir(1); }; addEventListener("keydown", function (e) { if (e.key === "ArrowRight") ir(1); if (e.key === "ArrowLeft") ir(-1); });
    esc.addEventListener("pointerdown", function (e) { if (!a && !e.button) toma = { x: e.clientX, y: e.clientY, id: e.pointerId, t: e.timeStamp }; });
    esc.addEventListener("pointermove", function (e) {
      if (!toma || e.pointerId !== toma.id) return; var dx = e.clientX - toma.x, dy = e.clientY - toma.y;
      if (!toma.a) { if (Math.abs(dx) < 8 || Math.abs(dx) < Math.abs(dy)) return; toma.a = levantar(dx < 0 ? 1 : -1, toma.y - lib.getBoundingClientRect().top > H * z * .4 ? H : 0); if (!toma.a) { toma = null; return; } toma.q = toma.a.q.slice(); try { esc.setPointerCapture(e.pointerId); } catch (x) { /* sin captura también funciona */ } }
      a.q = [toma.q[0] + a.dir * dx / z * (dos ? 1.25 : 1.7), a.cv + dy / z * .8 - (a.cv ? 1 : -1) * Math.min(H * .1, Math.abs(dx) / z * .25)]; doblar();
    });
    function fin(e) { var t = toma; toma = null; if (!t || !t.a) return; var dx = Math.abs(e.clientX - t.x); soltar(e.type === "pointerup" && (dx / Math.max(1, e.timeStamp - t.t) > .45 || Math.abs(a.q[0] - t.q[0]) / (2 * W) > .33), 380, .02); }
    esc.addEventListener("click", function (e) { if (!a && i === 0 && e.target.closest(".rv-tapa")) ir(1); });
    esc.addEventListener("pointerup", fin); esc.addEventListener("pointercancel", fin); addEventListener("resize", function () { if (a) { aire.classList.remove("si"); a = null; toma = null; } pintar(); }); pintar();
  }
  function guionRevista(d) {
    return "(" + hojear.toString() + ")(" + JSON.stringify({ pag: txt(d, "pagina", "Página"), pags: txt(d, "paginas", "Páginas"), de: txt(d, "de", "de"), tit: d.titulo || "", sub: d.subtitulo || "", color: colorTapa(d) }) + ",793.7," + (FORMATOS[formato(d)].alto / 25.4 * 96).toFixed(1) + ");";
  }

  /** El documento completo: "imprimir" (para el PDF) o "revista" (vista previa). */
  function documento(d, modo) {
    var c = claseDiseno(d), revista = modo === "revista";
    if (modo === "editor")
      return '<!doctype html><html lang="' + esc(d.idioma || "es") + '"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>' + esc(d.titulo) + "</title><style>" + CSS + cssMateriales(d, true) + "\n" + CSS_EDITOR + "</style></head><body>" +
        '<div class="alb ' + c + '">' + paginas(d).map(function (p, i) { return '<div class="ed-c" role="button" tabindex="0" aria-label="' + esc(txt(d, "pagina", "Página")) + " " + (i + 1) + '">' + p.html + '<span class="ed-n">' + (i + 1) + "</span></div>"; }).join("") + "</div><script>" + guionEditor() + "<\/script></body></html>";
    return '<!doctype html><html lang="' + esc(d.idioma || "es") + '"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover"><title>' + esc(d.titulo) + "</title><style>" + CSS + cssMateriales(d, revista) + "\n" + (revista ? CSS_REVISTA : "@page{size:210mm " + FORMATOS[formato(d)].alto + "mm;margin:0}" + CSS_IMPRIMIR) + "</style></head><body>" +
      (revista
        ? '<div class="rv alb ' + c + (d.noche == null ? "" : d.noche ? " noche" : " dia") + '"><div class="rv-escena"><div class="rv-libro"></div></div><div class="rv-barra"><button class="rv-ant" aria-label="' + esc(txt(d, "anterior", "Anterior")) + '">‹</button><span class="rv-cuenta" aria-live="polite"></span><button class="rv-sig" aria-label="' + esc(txt(d, "siguiente", "Siguiente")) + '">›</button></div>' + cuerpo(d) + "</div><script>" + guionRevista(d) + "<\/script>"
        : '<div class="alb ' + c + '">' + cuerpo(d) + "</div>") +
      "</body></html>";
  }

  raiz.AlbumSR = { medir: medir, materiales: cssMateriales, clase: claseDiseno, color: colorTapa, familias: FAMILIA, alto: altoPag, DISENOS: DISENOS, FORMATOS: FORMATOS, FILTROS: FILTROS, estiloFoto: estiloFoto, adornos: ADORNOS, filtroFoto: filtroFoto, paginas: paginas, ordenar: ordenar, calidad: calidad, documento: documento, css: CSS, version: 2 };
})(typeof window !== "undefined" ? window : this);

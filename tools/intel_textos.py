"""Inteligencia financiera (Base financiera: prueba diagnóstica; calculadoras para decidir; ruta de lectura de los 7 libros).
Escribe app/src/main/assets/intel/<idioma>.json (lo leen Android e iPhone; la web usa el español en 78-inteligencia.js).
Uso: python3 tools/intel_textos.py"""
import json, os
R = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "assets", "intel")
W = os.path.join(os.path.dirname(__file__), "..", "web", "js", "78-inteligencia-textos.js")
# Respuesta correcta de cada pregunta (índice). No se traduce.
OK = [0, 2, 1, 1, 1, 1, 0, 0, 2]
# Los libros de la colección Ruta a la Cima Financiera y las secciones que se recomiendan (títulos tal como están en los libros;
# no se traducen). Cada referencia: [libro, sección].
B, CA, CR, BR, CI, AS = "Base financiera", "Camino financiero", "Cargas financieras", "Brújula financiera", "Cima financiera", "Ascenso financiero"
# La sección de Base financiera que explica cada pregunta
REF = [[B, "Los tres caminos del dinero"], [B, "El dinero como almacén de valor"], [B, "Ejemplo de diversificación: La mochila del senderista financiero"],
       [B, "El flujo del dinero: Entradas y salidas"], [B, "Categorías de gastos: La carga en tu mochila"], [B, "Equipo financiero de alta montaña"],
       [B, "Pasivos que pueden parecer activos (pero no lo son)"], [B, "Identificación de gastos hormiga"], [B, "Uso inteligente de la deuda"]]
# La ruta de lectura: por la dimensión más débil, por el nivel en la montaña y por los hábitos que faltan (h0..h2)
RUTA = {
 "gastar": [[B, "Creación de presupuesto básico"], [CR, "Identificando Gastos Hormiga"]],
 "ahorrar": [[CA, "El arte del ahorro"], [CA, "El Fondo de Emergencia: Tu Refugio en la Tormenta"]],
 "deber": [[CR, "Dos Caminos Probados para Eliminar Deudas"], [CR, "Evitando el Sobreendeudamiento: Señales de Alerta"]],
 "crecer": [[CA, "La Multiplicación de tus Ingresos: Diversifica tu Fuente de Ganancias"], [BR, "Reinversión inteligente"]],
 "dar": [[B, "Donar: El dinero como herramienta de impacto"], [BR, "Economía colaborativa: la fuerza de la unión"]],
 "n1": [[CI, "Primeros auxilios financieros: Tu plan de supervivencia"], [AS, "Montaña del desarrollo financiero"]],
 "n2": [[CI, "Indicadores de salud financiera"], [CI, "Tu Primer Paso: El Plan de 7 Días"]],
 "n3": [[AS, "Indicadores de preparación para el ascenso"]],
 "n4": [[BR, "Pensar en retorno de inversión"], [B, "¿Qué pasa si NO diversificas?"]],
 "n6": [[B, "Crear un Legado: Planificación para el Futuro"]],
 "h0": [[B, "Registro de gastos diarios"]],
 "h1": [[CA, "El Fondo de Emergencia: Tu Refugio en la Tormenta"]],
 "h2": [[CR, "Método Cash Flow Index: Identificar la Deuda Más Peligrosa"]],
}
L = {}
L["es"] = {
 "t": "Inteligencia financiera",
 "d": "Lo que sabes, lo que haces y cómo decides con tu dinero. Sin juicios: es la foto de tu punto de partida.",
 "pt": "La prueba de Base financiera",
 "pd": "Doce preguntas: nueve de lo que sabes y tres de lo que haces. Responde sin buscar nada; nadie ve tus respuestas. Al final del libro (o en tres meses) la repites para ver cuánto subiste.",
 "nota": "Herramienta educativa; no es un instrumento validado científicamente. No mide tu inteligencia ni tu valor como persona.",
 "p1": "Primera parte: lo que sabes",
 "p2": "Segunda parte: lo que haces",
 "si": "Sí",
 "no": "No",
 "nose": "No sé",
 "calificar": "Ver mi puntaje",
 "empezar": "Hacer la prueba",
 "repetir": "Repetirla",
 "inicial": "Prueba inicial",
 "final": "Repetición",
 "res": "{n} de 12",
 "b0": "Estás en el punto de partida: el libro Base financiera está escrito para ti.",
 "b1": "Tienes una base que hay que ordenar.",
 "b2": "Tu base es firme: afínala y pasa a los siguientes libros.",
 "sabes": "Lo que sabes: {n} de 9",
 "haces": "Lo que haces: {n} de 3",
 "avance": "Subiste {n} desde tu primera prueba.",
 "igual": "Igual que tu primera prueba.",
 "bajo": "{n} menos que tu primera prueba: repasa los capítulos de abajo.",
 "correcta": "Correcta",
 "incorrecta": "Era: {r}",
 "q": [
  "Supón que tienes 100 dólares en una cuenta de ahorros y la tasa de interés es del 2 % anual. Si dejas el dinero cinco años sin tocarlo, ¿cuánto crees que tendrás?",
  "Imagina que la tasa de interés de tu cuenta de ahorros es del 1 % anual y la inflación es del 2 % anual. Dentro de un año, con el dinero de esa cuenta podrás comprar…",
  "¿Verdadero o falso? «Comprar acciones de una sola empresa suele dar un rendimiento más seguro que un fondo de acciones».",
  "Una persona con contrato de un salario mínimo de 2026 en Colombia ($1.750.905), que recibe auxilio de transporte, ¿cuánto recibe en su cuenta cada mes?",
  "¿Cuál de estos gastos es necesario y variable?",
  "Tienes $2.000.000 en la cuenta de ahorros y un CDT de $3.000.000, y debes $4.000.000. ¿Cuál es tu patrimonio neto?",
  "Según Base financiera, la moto que usas solo para ir al trabajo es…",
  "Un gasto hormiga es…",
  "Un préstamo «gota a gota» que cobra un 15 % mensual, comparado con la tasa de usura de diciembre de 2026 para créditos de consumo (29,27 % efectivo anual), es…"
 ],
 "o": [
  [
   "Más de 102 dólares.",
   "Exactamente 102 dólares.",
   "Menos de 102 dólares."
  ],
  [
   "Más que hoy.",
   "Lo mismo que hoy.",
   "Menos que hoy."
  ],
  [
   "Verdadero.",
   "Falso."
  ],
  [
   "$1.750.905.",
   "$1.859.928.",
   "$2.000.000."
  ],
  [
   "El arriendo.",
   "El mercado.",
   "Una suscripción que no usas."
  ],
  [
   "$9.000.000.",
   "$1.000.000.",
   "− $4.000.000."
  ],
  [
   "Un pasivo: cada mes te saca dinero en gasolina, mantenimiento y depreciación.",
   "Un activo, porque la puedes vender.",
   "Un ingreso."
  ],
  [
   "Un gasto pequeño y repetido que, sumado, pesa mucho en el mes.",
   "Cualquier gasto innecesario, sin importar su tamaño.",
   "Un gasto que solo hacen las personas de bajos ingresos."
  ],
  [
   "Más barato.",
   "Parecido.",
   "Muchísimo más caro."
  ]
 ],
 "x": [
  "Con interés, el dinero crece: al 2 % anual, en cinco años habrá más de 102 dólares, porque los intereses también ganan intereses.",
  "Si los precios suben más rápido que tu dinero, con el mismo dinero compras menos.",
  "Falso: poner todo en una sola empresa es más riesgoso que repartirlo entre muchas.",
  "$1.750.905 menos 8 % de salud y pensión, más $249.095 de auxilio de transporte.",
  "El mercado es necesario y cambia de un mes a otro.",
  "Patrimonio = activos − pasivos: $2.000.000 + $3.000.000 − $4.000.000 = $1.000.000.",
  "Si solo la usas para desplazarte, es un pasivo. Si la usas para generar ingresos (domicilios, transporte), se vuelve un activo.",
  "Pequeño, repetido y casi invisible: sumado al mes pesa mucho.",
  "Un 15 % mensual equivale a unos 435 % efectivo anual, cerca de quince veces la usura."
 ],
 "h": [
  "¿Sabes, con un margen de error de unos $20.000, cuánto gastaste la semana pasada?",
  "¿Tienes guardado, en un lugar distinto del dinero del día a día, al menos lo que tu hogar gasta en un mes en lo básico?",
  "¿Sabes cuánto suman las cuotas de todas tus deudas cada mes, incluidos el fiado y los préstamos de familiares?"
 ],
 "ct": "Calculadoras para decidir",
 "cd": "Antes de comprar o de firmar, haz la cuenta.",
 "hT": "¿Cuántas horas de trabajo te cuesta?",
 "hPrecio": "Precio",
 "hIng": "Lo que te queda al mes (después de impuestos)",
 "hHoras": "Horas que trabajas a la semana",
 "hRes": "Te cuesta {h} horas de trabajo: {d} días de 8 horas.",
 "hNota": "Tu hora vale {v}.",
 "cT": "Costo real de un crédito",
 "cMonto": "Te prestan",
 "cCuota": "Valor de la cuota mensual",
 "cN": "Número de cuotas",
 "cRes": "Tasa: {m} % mensual, que son {ea} % efectivo anual. Pagas en total {tot}: {int} de intereses.",
 "cUsura": "Está por encima de la usura ({u} % E.A.): es ilegal o un préstamo informal. No lo tomes.",
 "cCaro": "Es más cara que el 20 % E.A.: búscale una opción más barata.",
 "cOk": "Está en el rango sano (20 % E.A. o menos).",
 "iT": "Interés compuesto",
 "iInicial": "Ahorro inicial",
 "iMensual": "Aporte cada mes",
 "iTasa": "Rentabilidad efectiva anual (%)",
 "iAnios": "Años",
 "iRes": "Al final tendrías {f}: aportaste {a} y el interés sumó {i}.",
 "fT": "Inflación: lo que vale tu dinero mañana",
 "fMonto": "Dinero de hoy",
 "fInfl": "Inflación anual (%)",
 "fAnios": "Años",
 "fRes": "Dentro de {n} años, {m} comprará lo que hoy compran {r}. Para no perder, necesitarías tener {x}.",
 "kT": "¿De contado o a cuotas?",
 "kPrecio": "Precio de contado",
 "kCuota": "Valor de cada cuota",
 "kN": "Número de cuotas mensuales",
 "kRes": "A cuotas pagas {tot}: {s} más que de contado ({p} % más). Tasa implícita: {ea} % efectivo anual.",
 "kIgual": "A cuotas pagas lo mismo que de contado: no hay interés escondido.",
 "rT": "Tu ruta de lectura",
 "rD": "Lo que te conviene leer ahora en la colección Ruta a la Cima Financiera, según tus cifras y tu prueba.",
 "rDim": "Porque tu dimensión más débil es «{d}».",
 "rNivel": "Por tu nivel en la montaña: {n}.",
 "rPrueba": "Por la pregunta {n} de la prueba.",
 "rHab": "Porque en la prueba respondiste «no» a: {h}",
 "rVacio": "Anota al menos un mes de ingresos y gastos, o haz la prueba, y aquí aparecerá tu ruta."
}
L["en"] = {
 "t": "Financial intelligence",
 "d": "What you know, what you do and how you decide with your money. No judgment: it's a photo of your starting point.",
 "pt": "The Base financiera test",
 "pd": "Twelve questions: nine about what you know and three about what you do. Answer without looking anything up; nobody sees your answers. At the end of the book (or in three months) repeat it to see how much you've climbed.",
 "nota": "Educational tool; not a scientifically validated instrument. It doesn't measure your intelligence or your worth as a person.",
 "p1": "Part one: what you know",
 "p2": "Part two: what you do",
 "si": "Yes",
 "no": "No",
 "nose": "I don't know",
 "calificar": "See my score",
 "empezar": "Take the test",
 "repetir": "Take it again",
 "inicial": "First test",
 "final": "Retake",
 "res": "{n} of 12",
 "b0": "You're at the starting point: the book Base financiera was written for you.",
 "b1": "You have a base that needs some order.",
 "b2": "Your base is solid: fine-tune it and move on to the next books.",
 "sabes": "What you know: {n} of 9",
 "haces": "What you do: {n} of 3",
 "avance": "You climbed {n} since your first test.",
 "igual": "Same as your first test.",
 "bajo": "{n} less than your first test: review the chapters below.",
 "correcta": "Correct",
 "incorrecta": "It was: {r}",
 "q": [
  "Suppose you have 100 dollars in a savings account and the interest rate is 2% per year. If you leave the money untouched for five years, how much do you think you'll have?",
  "Imagine your savings account pays 1% a year and inflation is 2% a year. In one year, with the money in that account you'll be able to buy…",
  "True or false? \"Buying shares of a single company usually gives a safer return than a stock fund.\"",
  "A person in Colombia earning the 2026 minimum wage ($1,750,905) with a transport allowance — how much reaches their account each month?",
  "Which of these expenses is necessary and variable?",
  "You have $2,000,000 in a savings account and a $3,000,000 fixed-term deposit, and you owe $4,000,000. What is your net worth?",
  "According to Base financiera, the motorbike you use only to get to work is…",
  "A \"gasto hormiga\" (ant expense) is…",
  "A \"gota a gota\" loan charging 15% a month, compared with Colombia's December 2026 usury cap for consumer credit (29.27% effective annual), is…"
 ],
 "o": [
  [
   "More than 102 dollars.",
   "Exactly 102 dollars.",
   "Less than 102 dollars."
  ],
  [
   "More than today.",
   "The same as today.",
   "Less than today."
  ],
  [
   "True.",
   "False."
  ],
  [
   "$1,750,905.",
   "$1,859,928.",
   "$2,000,000."
  ],
  [
   "Rent.",
   "Groceries.",
   "A subscription you don't use."
  ],
  [
   "$9,000,000.",
   "$1,000,000.",
   "− $4,000,000."
  ],
  [
   "A liability: every month it takes money for fuel, maintenance and depreciation.",
   "An asset, because you can sell it.",
   "Income."
  ],
  [
   "A small, repeated expense that adds up to a lot over the month.",
   "Any unnecessary expense, whatever its size.",
   "An expense only low-income people have."
  ],
  [
   "Cheaper.",
   "Similar.",
   "Far more expensive."
  ]
 ],
 "x": [
  "With interest, money grows: at 2% a year, after five years there will be more than 102 dollars, because interest also earns interest.",
  "If prices rise faster than your money, the same money buys less.",
  "False: putting everything in one company is riskier than spreading it across many.",
  "$1,750,905 minus 8% for health and pension, plus a $249,095 transport allowance.",
  "Groceries are necessary and change from month to month.",
  "Net worth = assets − liabilities: $2,000,000 + $3,000,000 − $4,000,000 = $1,000,000.",
  "If you only use it to get around, it's a liability. If you use it to earn income (deliveries, transport), it becomes an asset.",
  "Small, repeated and almost invisible: added up over the month it weighs a lot.",
  "15% a month is about 435% effective annual, nearly fifteen times the usury cap."
 ],
 "h": [
  "Do you know, within about $20,000, how much you spent last week?",
  "Do you have saved, separate from day-to-day money, at least what your household spends on the basics in a month?",
  "Do you know how much all your debt payments add up to each month, including store credit and loans from family?"
 ],
 "ct": "Calculators for deciding",
 "cd": "Before buying or signing, do the math.",
 "hT": "How many hours of work does it cost?",
 "hPrecio": "Price",
 "hIng": "What you take home each month (after taxes)",
 "hHoras": "Hours you work per week",
 "hRes": "It costs you {h} hours of work: {d} 8-hour days.",
 "hNota": "Your hour is worth {v}.",
 "cT": "Real cost of a loan",
 "cMonto": "Amount lent",
 "cCuota": "Monthly payment",
 "cN": "Number of payments",
 "cRes": "Rate: {m}% monthly, which is {ea}% effective annual. You pay {tot} in total: {int} in interest.",
 "cUsura": "It's above the usury cap ({u}% EAR): illegal or an informal loan. Don't take it.",
 "cCaro": "It costs more than 20% EAR: look for a cheaper option.",
 "cOk": "It's in the healthy range (20% EAR or less).",
 "iT": "Compound interest",
 "iInicial": "Starting savings",
 "iMensual": "Monthly contribution",
 "iTasa": "Effective annual return (%)",
 "iAnios": "Years",
 "iRes": "In the end you'd have {f}: you put in {a} and interest added {i}.",
 "fT": "Inflation: what your money is worth tomorrow",
 "fMonto": "Money today",
 "fInfl": "Annual inflation (%)",
 "fAnios": "Years",
 "fRes": "In {n} years, {m} will buy what {r} buys today. To avoid losing, you'd need {x}.",
 "kT": "Cash or installments?",
 "kPrecio": "Cash price",
 "kCuota": "Each installment",
 "kN": "Number of monthly installments",
 "kRes": "In installments you pay {tot}: {s} more than cash ({p}% more). Implied rate: {ea}% effective annual.",
 "kIgual": "In installments you pay the same as cash: no hidden interest.",
 "rT": "Your reading route",
 "rD": "What you should read now in the Ruta a la Cima Financiera collection, based on your numbers and your test.",
 "rDim": "Because your weakest dimension is \"{d}\".",
 "rNivel": "Because of your level on the mountain: {n}.",
 "rPrueba": "Because of question {n} on the test.",
 "rHab": "Because on the test you answered \"no\" to: {h}",
 "rVacio": "Record at least one month of income and expenses, or take the test, and your route will appear here."
}
L["pt"] = {
 "t": "Inteligência financeira",
 "d": "O que você sabe, o que você faz e como decide com seu dinheiro. Sem julgamentos: é a foto do seu ponto de partida.",
 "pt": "O teste da Base financiera",
 "pd": "Doze perguntas: nove sobre o que você sabe e três sobre o que você faz. Responda sem pesquisar; ninguém vê suas respostas. No fim do livro (ou em três meses) repita para ver quanto subiu.",
 "nota": "Ferramenta educativa; não é um instrumento validado cientificamente. Não mede sua inteligência nem seu valor como pessoa.",
 "p1": "Primeira parte: o que você sabe",
 "p2": "Segunda parte: o que você faz",
 "si": "Sim",
 "no": "Não",
 "nose": "Não sei",
 "calificar": "Ver minha pontuação",
 "empezar": "Fazer o teste",
 "repetir": "Repetir",
 "inicial": "Teste inicial",
 "final": "Repetição",
 "res": "{n} de 12",
 "b0": "Você está no ponto de partida: o livro Base financiera foi escrito para você.",
 "b1": "Você tem uma base que precisa de ordem.",
 "b2": "Sua base é firme: ajuste-a e passe aos próximos livros.",
 "sabes": "O que você sabe: {n} de 9",
 "haces": "O que você faz: {n} de 3",
 "avance": "Você subiu {n} desde o primeiro teste.",
 "igual": "Igual ao seu primeiro teste.",
 "bajo": "{n} a menos que o primeiro teste: revise os capítulos abaixo.",
 "correcta": "Correta",
 "incorrecta": "Era: {r}",
 "q": [
  "Suponha que você tem 100 dólares numa conta poupança e a taxa de juros é de 2% ao ano. Se deixar o dinheiro cinco anos sem mexer, quanto acha que terá?",
  "Imagine que sua poupança rende 1% ao ano e a inflação é de 2% ao ano. Daqui a um ano, com o dinheiro dessa conta você poderá comprar…",
  "Verdadeiro ou falso? «Comprar ações de uma única empresa costuma dar um retorno mais seguro que um fundo de ações».",
  "Uma pessoa com contrato de um salário mínimo de 2026 na Colômbia ($1.750.905), que recebe auxílio-transporte, quanto recebe na conta por mês?",
  "Qual destes gastos é necessário e variável?",
  "Você tem $2.000.000 na poupança e um CDB de $3.000.000, e deve $4.000.000. Qual é o seu patrimônio líquido?",
  "Segundo Base financiera, a moto que você usa só para ir ao trabalho é…",
  "Um «gasto formiga» é…",
  "Um empréstimo «gota a gota» que cobra 15% ao mês, comparado com a taxa de usura de dezembro de 2026 para crédito ao consumo na Colômbia (29,27% efetivo anual), é…"
 ],
 "o": [
  [
   "Mais de 102 dólares.",
   "Exatamente 102 dólares.",
   "Menos de 102 dólares."
  ],
  [
   "Mais que hoje.",
   "O mesmo que hoje.",
   "Menos que hoje."
  ],
  [
   "Verdadeiro.",
   "Falso."
  ],
  [
   "$1.750.905.",
   "$1.859.928.",
   "$2.000.000."
  ],
  [
   "O aluguel.",
   "As compras do mercado.",
   "Uma assinatura que você não usa."
  ],
  [
   "$9.000.000.",
   "$1.000.000.",
   "− $4.000.000."
  ],
  [
   "Um passivo: todo mês tira dinheiro em gasolina, manutenção e depreciação.",
   "Um ativo, porque você pode vendê-la.",
   "Uma receita."
  ],
  [
   "Um gasto pequeno e repetido que, somado, pesa muito no mês.",
   "Qualquer gasto desnecessário, de qualquer tamanho.",
   "Um gasto que só pessoas de baixa renda fazem."
  ],
  [
   "Mais barato.",
   "Parecido.",
   "Muitíssimo mais caro."
  ]
 ],
 "x": [
  "Com juros, o dinheiro cresce: a 2% ao ano, em cinco anos haverá mais de 102 dólares, porque os juros também rendem juros.",
  "Se os preços sobem mais rápido que seu dinheiro, com o mesmo dinheiro você compra menos.",
  "Falso: pôr tudo numa só empresa é mais arriscado que dividir entre muitas.",
  "$1.750.905 menos 8% de saúde e previdência, mais $249.095 de auxílio-transporte.",
  "As compras do mercado são necessárias e mudam de um mês para outro.",
  "Patrimônio = ativos − passivos: $2.000.000 + $3.000.000 − $4.000.000 = $1.000.000.",
  "Se você só a usa para se deslocar, é um passivo. Se a usa para gerar renda (entregas, transporte), vira um ativo.",
  "Pequeno, repetido e quase invisível: somado no mês pesa muito.",
  "15% ao mês são cerca de 435% efetivo anual, quase quinze vezes a usura."
 ],
 "h": [
  "Você sabe, com margem de uns $20.000, quanto gastou na semana passada?",
  "Você tem guardado, separado do dinheiro do dia a dia, pelo menos o que sua casa gasta no básico em um mês?",
  "Você sabe quanto somam por mês todas as parcelas das suas dívidas, incluindo crediário e empréstimos de família?"
 ],
 "ct": "Calculadoras para decidir",
 "cd": "Antes de comprar ou assinar, faça a conta.",
 "hT": "Quantas horas de trabalho custa?",
 "hPrecio": "Preço",
 "hIng": "O que sobra por mês (depois de impostos)",
 "hHoras": "Horas que você trabalha por semana",
 "hRes": "Custa {h} horas de trabalho: {d} dias de 8 horas.",
 "hNota": "Sua hora vale {v}.",
 "cT": "Custo real de um crédito",
 "cMonto": "Valor emprestado",
 "cCuota": "Valor da parcela mensal",
 "cN": "Número de parcelas",
 "cRes": "Taxa: {m}% ao mês, que são {ea}% efetivo anual. Você paga ao todo {tot}: {int} de juros.",
 "cUsura": "Está acima da usura ({u}% a.a.): é ilegal ou um empréstimo informal. Não aceite.",
 "cCaro": "É mais cara que 20% a.a.: procure uma opção mais barata.",
 "cOk": "Está na faixa saudável (20% a.a. ou menos).",
 "iT": "Juros compostos",
 "iInicial": "Poupança inicial",
 "iMensual": "Aporte mensal",
 "iTasa": "Rentabilidade efetiva anual (%)",
 "iAnios": "Anos",
 "iRes": "No fim você teria {f}: aportou {a} e os juros somaram {i}.",
 "fT": "Inflação: quanto vale seu dinheiro amanhã",
 "fMonto": "Dinheiro de hoje",
 "fInfl": "Inflação anual (%)",
 "fAnios": "Anos",
 "fRes": "Daqui a {n} anos, {m} comprará o que hoje compram {r}. Para não perder, você precisaria ter {x}.",
 "kT": "À vista ou parcelado?",
 "kPrecio": "Preço à vista",
 "kCuota": "Valor de cada parcela",
 "kN": "Número de parcelas mensais",
 "kRes": "Parcelado você paga {tot}: {s} a mais que à vista ({p}% a mais). Taxa implícita: {ea}% efetivo anual.",
 "kIgual": "Parcelado você paga o mesmo que à vista: não há juros escondidos.",
 "rT": "Sua rota de leitura",
 "rD": "O que convém ler agora na coleção Ruta a la Cima Financiera, segundo seus números e seu teste.",
 "rDim": "Porque sua dimensão mais fraca é «{d}».",
 "rNivel": "Pelo seu nível na montanha: {n}.",
 "rPrueba": "Pela pergunta {n} do teste.",
 "rHab": "Porque no teste você respondeu «não» a: {h}",
 "rVacio": "Registre pelo menos um mês de receitas e gastos, ou faça o teste, e aqui aparecerá sua rota."
}
L["fr"] = {
 "t": "Intelligence financière",
 "d": "Ce que vous savez, ce que vous faites et comment vous décidez avec votre argent. Sans jugement : c'est la photo de votre point de départ.",
 "pt": "Le test de Base financiera",
 "pd": "Douze questions : neuf sur ce que vous savez et trois sur ce que vous faites. Répondez sans rien chercher ; personne ne voit vos réponses. À la fin du livre (ou dans trois mois), refaites-le pour voir combien vous avez progressé.",
 "nota": "Outil éducatif ; ce n'est pas un instrument validé scientifiquement. Il ne mesure ni votre intelligence ni votre valeur.",
 "p1": "Première partie : ce que vous savez",
 "p2": "Deuxième partie : ce que vous faites",
 "si": "Oui",
 "no": "Non",
 "nose": "Je ne sais pas",
 "calificar": "Voir mon score",
 "empezar": "Faire le test",
 "repetir": "Le refaire",
 "inicial": "Premier test",
 "final": "Nouveau passage",
 "res": "{n} sur 12",
 "b0": "Vous êtes au point de départ : le livre Base financiera est écrit pour vous.",
 "b1": "Vous avez une base qu'il faut mettre en ordre.",
 "b2": "Votre base est solide : affinez-la et passez aux livres suivants.",
 "sabes": "Ce que vous savez : {n} sur 9",
 "haces": "Ce que vous faites : {n} sur 3",
 "avance": "Vous avez gagné {n} depuis votre premier test.",
 "igual": "Comme votre premier test.",
 "bajo": "{n} de moins que votre premier test : relisez les chapitres ci-dessous.",
 "correcta": "Correct",
 "incorrecta": "C'était : {r}",
 "q": [
  "Supposons que vous avez 100 dollars sur un compte d'épargne à 2 % par an. Si vous n'y touchez pas pendant cinq ans, combien pensez-vous avoir ?",
  "Imaginez que votre compte d'épargne rapporte 1 % par an et que l'inflation est de 2 % par an. Dans un an, avec cet argent vous pourrez acheter…",
  "Vrai ou faux ? « Acheter les actions d'une seule entreprise donne généralement un rendement plus sûr qu'un fonds d'actions. »",
  "Une personne payée au salaire minimum 2026 en Colombie (1 750 905 $) avec l'aide au transport, combien reçoit-elle sur son compte chaque mois ?",
  "Laquelle de ces dépenses est nécessaire et variable ?",
  "Vous avez 2 000 000 $ sur un compte d'épargne et un dépôt à terme de 3 000 000 $, et vous devez 4 000 000 $. Quel est votre patrimoine net ?",
  "Selon Base financiera, la moto que vous utilisez seulement pour aller au travail est…",
  "Une « dépense fourmi » est…",
  "Un prêt « gota a gota » à 15 % par mois, comparé au taux d'usure de décembre 2026 pour le crédit à la consommation en Colombie (29,27 % effectif annuel), est…"
 ],
 "o": [
  [
   "Plus de 102 dollars.",
   "Exactement 102 dollars.",
   "Moins de 102 dollars."
  ],
  [
   "Plus qu'aujourd'hui.",
   "Autant qu'aujourd'hui.",
   "Moins qu'aujourd'hui."
  ],
  [
   "Vrai.",
   "Faux."
  ],
  [
   "1 750 905 $.",
   "1 859 928 $.",
   "2 000 000 $."
  ],
  [
   "Le loyer.",
   "Les courses.",
   "Un abonnement que vous n'utilisez pas."
  ],
  [
   "9 000 000 $.",
   "1 000 000 $.",
   "− 4 000 000 $."
  ],
  [
   "Un passif : chaque mois elle vous coûte en essence, entretien et dépréciation.",
   "Un actif, car vous pouvez la vendre.",
   "Un revenu."
  ],
  [
   "Une petite dépense répétée qui, additionnée, pèse lourd dans le mois.",
   "Toute dépense inutile, quelle que soit sa taille.",
   "Une dépense que seules les personnes à faible revenu font."
  ],
  [
   "Moins cher.",
   "Similaire.",
   "Beaucoup plus cher."
  ]
 ],
 "x": [
  "Avec les intérêts, l'argent grandit : à 2 % par an, en cinq ans il y aura plus de 102 dollars, car les intérêts rapportent aussi des intérêts.",
  "Si les prix montent plus vite que votre argent, le même argent achète moins.",
  "Faux : tout mettre dans une seule entreprise est plus risqué que de répartir entre plusieurs.",
  "1 750 905 $ moins 8 % de santé et retraite, plus 249 095 $ d'aide au transport.",
  "Les courses sont nécessaires et changent d'un mois à l'autre.",
  "Patrimoine = actifs − passifs : 2 000 000 $ + 3 000 000 $ − 4 000 000 $ = 1 000 000 $.",
  "Si vous l'utilisez seulement pour vous déplacer, c'est un passif. Si elle vous rapporte (livraisons, transport), elle devient un actif.",
  "Petite, répétée et presque invisible : additionnée sur le mois, elle pèse lourd.",
  "15 % par mois, c'est environ 435 % effectif annuel, presque quinze fois le taux d'usure."
 ],
 "h": [
  "Savez-vous, à 20 000 $ près, combien vous avez dépensé la semaine dernière ?",
  "Avez-vous de côté, séparé de l'argent du quotidien, au moins ce que votre foyer dépense en un mois pour l'essentiel ?",
  "Savez-vous combien font chaque mois toutes vos mensualités de dettes, y compris crédits en magasin et prêts de la famille ?"
 ],
 "ct": "Calculatrices pour décider",
 "cd": "Avant d'acheter ou de signer, faites le calcul.",
 "hT": "Combien d'heures de travail cela coûte ?",
 "hPrecio": "Prix",
 "hIng": "Ce qu'il vous reste par mois (après impôts)",
 "hHoras": "Heures travaillées par semaine",
 "hRes": "Cela vous coûte {h} heures de travail : {d} journées de 8 heures.",
 "hNota": "Votre heure vaut {v}.",
 "cT": "Coût réel d'un crédit",
 "cMonto": "Montant prêté",
 "cCuota": "Mensualité",
 "cN": "Nombre de mensualités",
 "cRes": "Taux : {m} % par mois, soit {ea} % effectif annuel. Vous payez au total {tot} : {int} d'intérêts.",
 "cUsura": "C'est au-dessus du taux d'usure ({u} % TEA) : illégal ou prêt informel. Ne le prenez pas.",
 "cCaro": "C'est plus cher que 20 % TEA : cherchez une option moins chère.",
 "cOk": "C'est dans la zone saine (20 % TEA ou moins).",
 "iT": "Intérêts composés",
 "iInicial": "Épargne de départ",
 "iMensual": "Versement mensuel",
 "iTasa": "Rendement effectif annuel (%)",
 "iAnios": "Années",
 "iRes": "À la fin vous auriez {f} : vous avez versé {a} et les intérêts ont ajouté {i}.",
 "fT": "Inflation : ce que vaudra votre argent demain",
 "fMonto": "Argent d'aujourd'hui",
 "fInfl": "Inflation annuelle (%)",
 "fAnios": "Années",
 "fRes": "Dans {n} ans, {m} achètera ce que {r} achète aujourd'hui. Pour ne pas perdre, il vous faudrait {x}.",
 "kT": "Comptant ou en plusieurs fois ?",
 "kPrecio": "Prix comptant",
 "kCuota": "Montant de chaque échéance",
 "kN": "Nombre d'échéances mensuelles",
 "kRes": "En plusieurs fois vous payez {tot} : {s} de plus qu'au comptant ({p} % de plus). Taux implicite : {ea} % effectif annuel.",
 "kIgual": "En plusieurs fois vous payez autant qu'au comptant : pas d'intérêts cachés.",
 "rT": "Votre parcours de lecture",
 "rD": "Ce qu'il vaut mieux lire maintenant dans la collection Ruta a la Cima Financiera, selon vos chiffres et votre test.",
 "rDim": "Parce que votre dimension la plus faible est « {d} ».",
 "rNivel": "Selon votre niveau sur la montagne : {n}.",
 "rPrueba": "À cause de la question {n} du test.",
 "rHab": "Parce qu'au test vous avez répondu « non » à : {h}",
 "rVacio": "Notez au moins un mois de revenus et de dépenses, ou faites le test, et votre parcours apparaîtra ici."
}
L["de"] = {
 "t": "Finanzielle Intelligenz",
 "d": "Was du weißt, was du tust und wie du mit deinem Geld entscheidest. Ohne Urteil: ein Foto deines Ausgangspunkts.",
 "pt": "Der Test zu Base financiera",
 "pd": "Zwölf Fragen: neun zu deinem Wissen und drei zu deinem Handeln. Antworte, ohne etwas nachzuschlagen; niemand sieht deine Antworten. Am Ende des Buches (oder in drei Monaten) wiederholst du ihn und siehst, wie weit du gestiegen bist.",
 "nota": "Lernwerkzeug, kein wissenschaftlich validiertes Instrument. Es misst weder deine Intelligenz noch deinen Wert als Mensch.",
 "p1": "Teil eins: was du weißt",
 "p2": "Teil zwei: was du tust",
 "si": "Ja",
 "no": "Nein",
 "nose": "Weiß nicht",
 "calificar": "Ergebnis ansehen",
 "empezar": "Test machen",
 "repetir": "Wiederholen",
 "inicial": "Erster Test",
 "final": "Wiederholung",
 "res": "{n} von 12",
 "b0": "Du stehst am Ausgangspunkt: Das Buch Base financiera ist für dich geschrieben.",
 "b1": "Du hast eine Basis, die Ordnung braucht.",
 "b2": "Deine Basis ist fest: Verfeinere sie und geh zu den nächsten Büchern.",
 "sabes": "Was du weißt: {n} von 9",
 "haces": "Was du tust: {n} von 3",
 "avance": "Du bist seit deinem ersten Test um {n} gestiegen.",
 "igual": "Gleich wie dein erster Test.",
 "bajo": "{n} weniger als dein erster Test: Lies die Kapitel unten noch einmal.",
 "correcta": "Richtig",
 "incorrecta": "Richtig war: {r}",
 "q": [
  "Angenommen, du hast 100 Dollar auf einem Sparkonto mit 2 % Zinsen pro Jahr. Wenn du das Geld fünf Jahre lang nicht anrührst, wie viel wirst du haben?",
  "Stell dir vor, dein Sparkonto bringt 1 % pro Jahr und die Inflation beträgt 2 % pro Jahr. In einem Jahr kannst du mit dem Geld auf diesem Konto…",
  "Richtig oder falsch? „Aktien eines einzigen Unternehmens bringen meist eine sicherere Rendite als ein Aktienfonds.“",
  "Eine Person in Kolumbien mit dem Mindestlohn 2026 (1.750.905 $) und Transportzuschuss – wie viel kommt jeden Monat auf ihrem Konto an?",
  "Welche dieser Ausgaben ist notwendig und variabel?",
  "Du hast 2.000.000 $ auf dem Sparkonto und 3.000.000 $ als Festgeld und schuldest 4.000.000 $. Wie hoch ist dein Nettovermögen?",
  "Laut Base financiera ist das Motorrad, mit dem du nur zur Arbeit fährst…",
  "Eine „Ameisenausgabe“ ist…",
  "Ein „gota a gota“-Kredit mit 15 % pro Monat ist im Vergleich zur kolumbianischen Wuchergrenze für Konsumkredite im Dezember 2026 (29,27 % effektiv pro Jahr)…"
 ],
 "o": [
  [
   "Mehr als 102 Dollar.",
   "Genau 102 Dollar.",
   "Weniger als 102 Dollar."
  ],
  [
   "mehr kaufen als heute.",
   "gleich viel kaufen wie heute.",
   "weniger kaufen als heute."
  ],
  [
   "Richtig.",
   "Falsch."
  ],
  [
   "1.750.905 $.",
   "1.859.928 $.",
   "2.000.000 $."
  ],
  [
   "Die Miete.",
   "Der Lebensmitteleinkauf.",
   "Ein Abo, das du nicht nutzt."
  ],
  [
   "9.000.000 $.",
   "1.000.000 $.",
   "− 4.000.000 $."
  ],
  [
   "eine Verbindlichkeit: Jeden Monat kostet es Benzin, Wartung und Wertverlust.",
   "ein Vermögenswert, weil du es verkaufen kannst.",
   "ein Einkommen."
  ],
  [
   "Eine kleine, wiederholte Ausgabe, die sich im Monat zu viel summiert.",
   "Jede unnötige Ausgabe, egal wie groß.",
   "Eine Ausgabe, die nur Menschen mit wenig Einkommen haben."
  ],
  [
   "billiger.",
   "ähnlich.",
   "viel, viel teurer."
  ]
 ],
 "x": [
  "Mit Zinsen wächst Geld: Bei 2 % pro Jahr sind es nach fünf Jahren mehr als 102 Dollar, weil auch die Zinsen Zinsen bringen.",
  "Wenn die Preise schneller steigen als dein Geld, kaufst du mit demselben Geld weniger.",
  "Falsch: Alles in ein einziges Unternehmen zu stecken ist riskanter, als es auf viele zu verteilen.",
  "1.750.905 $ minus 8 % für Kranken- und Rentenversicherung, plus 249.095 $ Transportzuschuss.",
  "Lebensmittel sind notwendig und ändern sich von Monat zu Monat.",
  "Nettovermögen = Vermögen − Schulden: 2.000.000 $ + 3.000.000 $ − 4.000.000 $ = 1.000.000 $.",
  "Wenn du es nur zum Fahren nutzt, ist es eine Verbindlichkeit. Wenn du damit Geld verdienst (Lieferungen, Transport), wird es ein Vermögenswert.",
  "Klein, wiederholt und fast unsichtbar: Über den Monat summiert wiegt sie viel.",
  "15 % pro Monat sind etwa 435 % effektiv pro Jahr, fast das Fünfzehnfache der Wuchergrenze."
 ],
 "h": [
  "Weißt du auf etwa 20.000 $ genau, wie viel du letzte Woche ausgegeben hast?",
  "Hast du, getrennt vom Alltagsgeld, mindestens so viel zurückgelegt, wie dein Haushalt in einem Monat für das Nötigste ausgibt?",
  "Weißt du, wie viel alle deine Schuldenraten pro Monat zusammen ausmachen, einschließlich Ratenkäufen und Krediten von der Familie?"
 ],
 "ct": "Rechner zum Entscheiden",
 "cd": "Bevor du kaufst oder unterschreibst, rechne nach.",
 "hT": "Wie viele Arbeitsstunden kostet es?",
 "hPrecio": "Preis",
 "hIng": "Was dir im Monat bleibt (nach Steuern)",
 "hHoras": "Arbeitsstunden pro Woche",
 "hRes": "Es kostet dich {h} Arbeitsstunden: {d} Tage zu 8 Stunden.",
 "hNota": "Deine Stunde ist {v} wert.",
 "cT": "Echte Kosten eines Kredits",
 "cMonto": "Kreditbetrag",
 "cCuota": "Monatliche Rate",
 "cN": "Anzahl der Raten",
 "cRes": "Zinssatz: {m} % pro Monat, also {ea} % effektiv pro Jahr. Du zahlst insgesamt {tot}: {int} Zinsen.",
 "cUsura": "Er liegt über der Wuchergrenze ({u} % eff. p. a.): illegal oder ein informeller Kredit. Nimm ihn nicht.",
 "cCaro": "Er kostet mehr als 20 % eff. p. a.: Such eine günstigere Option.",
 "cOk": "Er liegt im gesunden Bereich (20 % eff. p. a. oder weniger).",
 "iT": "Zinseszins",
 "iInicial": "Startguthaben",
 "iMensual": "Monatliche Einzahlung",
 "iTasa": "Effektive Jahresrendite (%)",
 "iAnios": "Jahre",
 "iRes": "Am Ende hättest du {f}: Du hast {a} eingezahlt und die Zinsen haben {i} beigetragen.",
 "fT": "Inflation: Was dein Geld morgen wert ist",
 "fMonto": "Geld heute",
 "fInfl": "Jährliche Inflation (%)",
 "fAnios": "Jahre",
 "fRes": "In {n} Jahren kauft {m} so viel wie heute {r}. Um nichts zu verlieren, bräuchtest du {x}.",
 "kT": "Bar oder in Raten?",
 "kPrecio": "Barpreis",
 "kCuota": "Höhe jeder Rate",
 "kN": "Anzahl der Monatsraten",
 "kRes": "In Raten zahlst du {tot}: {s} mehr als bar ({p} % mehr). Impliziter Zinssatz: {ea} % effektiv pro Jahr.",
 "kIgual": "In Raten zahlst du dasselbe wie bar: keine versteckten Zinsen.",
 "rT": "Deine Leseroute",
 "rD": "Was du jetzt in der Reihe Ruta a la Cima Financiera lesen solltest, nach deinen Zahlen und deinem Test.",
 "rDim": "Weil deine schwächste Dimension „{d}“ ist.",
 "rNivel": "Wegen deiner Stufe auf dem Berg: {n}.",
 "rPrueba": "Wegen Frage {n} im Test.",
 "rHab": "Weil du im Test „nein“ geantwortet hast auf: {h}",
 "rVacio": "Trag mindestens einen Monat Einnahmen und Ausgaben ein oder mach den Test, dann erscheint hier deine Route."
}
L["it"] = {
 "t": "Intelligenza finanziaria",
 "d": "Ciò che sai, ciò che fai e come decidi con i tuoi soldi. Senza giudizi: è la foto del tuo punto di partenza.",
 "pt": "Il test di Base financiera",
 "pd": "Dodici domande: nove su ciò che sai e tre su ciò che fai. Rispondi senza cercare nulla; nessuno vede le tue risposte. Alla fine del libro (o fra tre mesi) ripetilo per vedere quanto sei salito.",
 "nota": "Strumento educativo; non è uno strumento validato scientificamente. Non misura la tua intelligenza né il tuo valore come persona.",
 "p1": "Prima parte: ciò che sai",
 "p2": "Seconda parte: ciò che fai",
 "si": "Sì",
 "no": "No",
 "nose": "Non so",
 "calificar": "Vedi il mio punteggio",
 "empezar": "Fai il test",
 "repetir": "Ripetilo",
 "inicial": "Primo test",
 "final": "Ripetizione",
 "res": "{n} su 12",
 "b0": "Sei al punto di partenza: il libro Base financiera è scritto per te.",
 "b1": "Hai una base che va messa in ordine.",
 "b2": "La tua base è solida: rifiniscila e passa ai libri successivi.",
 "sabes": "Ciò che sai: {n} su 9",
 "haces": "Ciò che fai: {n} su 3",
 "avance": "Sei salito di {n} dal primo test.",
 "igual": "Uguale al tuo primo test.",
 "bajo": "{n} in meno del primo test: ripassa i capitoli qui sotto.",
 "correcta": "Corretta",
 "incorrecta": "Era: {r}",
 "q": [
  "Supponi di avere 100 dollari su un conto di risparmio con un tasso del 2% annuo. Se lasci il denaro intatto per cinque anni, quanto pensi di avere?",
  "Immagina che il tuo conto renda l'1% annuo e l'inflazione sia del 2% annuo. Fra un anno, con il denaro di quel conto potrai comprare…",
  "Vero o falso? «Comprare azioni di una sola azienda dà di solito un rendimento più sicuro di un fondo azionario».",
  "Una persona in Colombia con il salario minimo 2026 ($1.750.905) e il sussidio di trasporto, quanto riceve sul conto ogni mese?",
  "Quale di queste spese è necessaria e variabile?",
  "Hai $2.000.000 sul conto di risparmio e un deposito vincolato di $3.000.000, e devi $4.000.000. Qual è il tuo patrimonio netto?",
  "Secondo Base financiera, la moto che usi solo per andare al lavoro è…",
  "Una «spesa formica» è…",
  "Un prestito «gota a gota» al 15% mensile, rispetto al tasso d'usura colombiano di dicembre 2026 per il credito al consumo (29,27% effettivo annuo), è…"
 ],
 "o": [
  [
   "Più di 102 dollari.",
   "Esattamente 102 dollari.",
   "Meno di 102 dollari."
  ],
  [
   "Più di oggi.",
   "Lo stesso di oggi.",
   "Meno di oggi."
  ],
  [
   "Vero.",
   "Falso."
  ],
  [
   "$1.750.905.",
   "$1.859.928.",
   "$2.000.000."
  ],
  [
   "L'affitto.",
   "La spesa alimentare.",
   "Un abbonamento che non usi."
  ],
  [
   "$9.000.000.",
   "$1.000.000.",
   "− $4.000.000."
  ],
  [
   "Una passività: ogni mese ti costa benzina, manutenzione e svalutazione.",
   "Un'attività, perché puoi venderla.",
   "Un'entrata."
  ],
  [
   "Una spesa piccola e ripetuta che, sommata, pesa molto nel mese.",
   "Qualsiasi spesa inutile, di qualunque importo.",
   "Una spesa che fanno solo le persone a basso reddito."
  ],
  [
   "Più economico.",
   "Simile.",
   "Enormemente più caro."
  ]
 ],
 "x": [
  "Con gli interessi il denaro cresce: al 2% annuo, dopo cinque anni ci saranno più di 102 dollari, perché anche gli interessi producono interessi.",
  "Se i prezzi salgono più in fretta dei tuoi soldi, con gli stessi soldi compri meno.",
  "Falso: mettere tutto in una sola azienda è più rischioso che distribuirlo su molte.",
  "$1.750.905 meno l'8% di sanità e pensione, più $249.095 di sussidio di trasporto.",
  "La spesa alimentare è necessaria e cambia da un mese all'altro.",
  "Patrimonio = attività − passività: $2.000.000 + $3.000.000 − $4.000.000 = $1.000.000.",
  "Se la usi solo per spostarti è una passività. Se la usi per guadagnare (consegne, trasporto), diventa un'attività.",
  "Piccola, ripetuta e quasi invisibile: sommata nel mese pesa molto.",
  "Il 15% mensile è circa il 435% effettivo annuo, quasi quindici volte il tasso d'usura."
 ],
 "h": [
  "Sai, con un margine di circa $20.000, quanto hai speso la settimana scorsa?",
  "Hai da parte, separato dai soldi di tutti i giorni, almeno quanto la tua casa spende per l'essenziale in un mese?",
  "Sai quanto sommano ogni mese tutte le rate dei tuoi debiti, compresi acquisti a rate e prestiti dei familiari?"
 ],
 "ct": "Calcolatrici per decidere",
 "cd": "Prima di comprare o firmare, fai il conto.",
 "hT": "Quante ore di lavoro costa?",
 "hPrecio": "Prezzo",
 "hIng": "Quello che ti resta al mese (dopo le tasse)",
 "hHoras": "Ore lavorate a settimana",
 "hRes": "Ti costa {h} ore di lavoro: {d} giornate da 8 ore.",
 "hNota": "La tua ora vale {v}.",
 "cT": "Costo reale di un credito",
 "cMonto": "Importo prestato",
 "cCuota": "Rata mensile",
 "cN": "Numero di rate",
 "cRes": "Tasso: {m}% mensile, cioè {ea}% effettivo annuo. Paghi in totale {tot}: {int} di interessi.",
 "cUsura": "È sopra il tasso d'usura ({u}% annuo eff.): illegale o un prestito informale. Non prenderlo.",
 "cCaro": "Costa più del 20% annuo eff.: cerca un'opzione più economica.",
 "cOk": "È nella fascia sana (20% annuo eff. o meno).",
 "iT": "Interesse composto",
 "iInicial": "Risparmio iniziale",
 "iMensual": "Versamento mensile",
 "iTasa": "Rendimento effettivo annuo (%)",
 "iAnios": "Anni",
 "iRes": "Alla fine avresti {f}: hai versato {a} e gli interessi hanno aggiunto {i}.",
 "fT": "Inflazione: quanto vale domani il tuo denaro",
 "fMonto": "Denaro di oggi",
 "fInfl": "Inflazione annua (%)",
 "fAnios": "Anni",
 "fRes": "Fra {n} anni, {m} comprerà ciò che oggi comprano {r}. Per non perdere, ti servirebbero {x}.",
 "kT": "In contanti o a rate?",
 "kPrecio": "Prezzo in contanti",
 "kCuota": "Importo di ogni rata",
 "kN": "Numero di rate mensili",
 "kRes": "A rate paghi {tot}: {s} in più che in contanti ({p}% in più). Tasso implicito: {ea}% effettivo annuo.",
 "kIgual": "A rate paghi lo stesso che in contanti: nessun interesse nascosto.",
 "rT": "Il tuo percorso di lettura",
 "rD": "Cosa conviene leggere ora nella collana Ruta a la Cima Financiera, in base ai tuoi numeri e al tuo test.",
 "rDim": "Perché la tua dimensione più debole è «{d}».",
 "rNivel": "Per il tuo livello sulla montagna: {n}.",
 "rPrueba": "Per la domanda {n} del test.",
 "rHab": "Perché nel test hai risposto «no» a: {h}",
 "rVacio": "Registra almeno un mese di entrate e uscite, o fai il test, e qui apparirà il tuo percorso."
}
L["zh"] = {
 "t": "财务智慧",
 "d": "你知道什么、你做了什么，以及你如何用钱做决定。不评判：这是你起点的一张照片。",
 "pt": "Base financiera 测验",
 "pd": "十二道题：九道关于你知道什么，三道关于你做了什么。不要查资料作答；没有人会看到你的答案。读完这本书（或三个月后）再做一次，看看你爬升了多少。",
 "nota": "教育工具，并非经过科学验证的量表。它不衡量你的智力，也不衡量你作为人的价值。",
 "p1": "第一部分：你知道什么",
 "p2": "第二部分：你做了什么",
 "si": "是",
 "no": "否",
 "nose": "不知道",
 "calificar": "查看我的分数",
 "empezar": "开始测验",
 "repetir": "再做一次",
 "inicial": "首次测验",
 "final": "重测",
 "res": "{n} / 12",
 "b0": "你在起点：Base financiera 这本书正是为你写的。",
 "b1": "你有基础，但需要整理。",
 "b2": "你的基础很稳：再打磨一下，就可以读下一本书了。",
 "sabes": "你知道的：{n} / 9",
 "haces": "你做到的：{n} / 3",
 "avance": "比首次测验提高了 {n}。",
 "igual": "与首次测验相同。",
 "bajo": "比首次测验少 {n}：复习下面的章节。",
 "correcta": "正确",
 "incorrecta": "正确答案：{r}",
 "q": [
  "假设你的储蓄账户里有 100 美元，年利率为 2%。如果五年不动这笔钱，你认为会有多少？",
  "假设你的储蓄账户年利率为 1%，通货膨胀率为每年 2%。一年后，用这个账户里的钱你能买到……",
  "对还是错？「只买一家公司的股票，通常比股票基金的回报更稳妥。」",
  "在哥伦比亚领取 2026 年最低工资（$1,750,905）并有交通补贴的人，每月实际到账多少？",
  "下列哪项支出是必要且可变的？",
  "你的储蓄账户有 $2,000,000，还有一笔 $3,000,000 的定期存款，欠债 $4,000,000。你的净资产是多少？",
  "按照 Base financiera 的说法，只用来上班的摩托车是……",
  "「蚂蚁支出」是……",
  "每月收取 15% 的「gota a gota」高利贷，与哥伦比亚 2026 年 12 月消费贷款高利贷上限（年实际利率 29.27%）相比……"
 ],
 "o": [
  [
   "多于 102 美元。",
   "正好 102 美元。",
   "少于 102 美元。"
  ],
  [
   "比今天多。",
   "和今天一样。",
   "比今天少。"
  ],
  [
   "对。",
   "错。"
  ],
  [
   "$1,750,905。",
   "$1,859,928。",
   "$2,000,000。"
  ],
  [
   "房租。",
   "日常采购（食品杂货）。",
   "一个你不用的订阅。"
  ],
  [
   "$9,000,000。",
   "$1,000,000。",
   "− $4,000,000。"
  ],
  [
   "负债：每月都要花钱加油、保养，还会折旧。",
   "资产，因为可以卖掉。",
   "收入。"
  ],
  [
   "一笔小而重复的支出，累积起来在一个月里很重。",
   "任何不必要的支出，不论大小。",
   "只有低收入者才有的支出。"
  ],
  [
   "更便宜。",
   "差不多。",
   "贵得多。"
  ]
 ],
 "x": [
  "有利息，钱会增长：年利率 2%，五年后会超过 102 美元，因为利息也会生利息。",
  "如果物价涨得比你的钱快，同样的钱就买得更少。",
  "错：把钱都放在一家公司比分散到许多公司风险更大。",
  "$1,750,905 减去 8% 的医疗和养老金，加上 $249,095 的交通补贴。",
  "食品杂货是必要的，而且每个月都不同。",
  "净资产 = 资产 − 负债：$2,000,000 + $3,000,000 − $4,000,000 = $1,000,000。",
  "如果只用来代步，它是负债；如果用它赚钱（送货、载客），它就变成资产。",
  "小、重复、几乎看不见：一个月累积起来很重。",
  "每月 15% 约等于年实际利率 435%，几乎是高利贷上限的十五倍。"
 ],
 "h": [
  "你知道（误差约 $20,000 以内）上周花了多少钱吗？",
  "你是否在日常用钱之外，单独存有至少够家里一个月基本开销的钱？",
  "你知道所有债务每月的还款合计是多少吗？包括商店分期和向家人借的钱。"
 ],
 "ct": "帮你做决定的计算器",
 "cd": "购买或签字之前，先算一算。",
 "hT": "这要花你几个小时的工作？",
 "hPrecio": "价格",
 "hIng": "每月到手收入（税后）",
 "hHoras": "每周工作小时数",
 "hRes": "这要花你 {h} 小时的工作：{d} 个 8 小时工作日。",
 "hNota": "你的一小时值 {v}。",
 "cT": "贷款的真实成本",
 "cMonto": "借款金额",
 "cCuota": "每月还款额",
 "cN": "还款期数",
 "cRes": "利率：月利率 {m}%，即年实际利率 {ea}%。你总共支付 {tot}，其中利息 {int}。",
 "cUsura": "高于高利贷上限（年实际 {u}%）：违法或属于非正规借贷。不要借。",
 "cCaro": "高于年实际 20%：找更便宜的选择。",
 "cOk": "在健康范围内（年实际 20% 或以下）。",
 "iT": "复利",
 "iInicial": "初始储蓄",
 "iMensual": "每月存入",
 "iTasa": "年实际收益率（%）",
 "iAnios": "年数",
 "iRes": "最终你会有 {f}：你存入 {a}，利息增加了 {i}。",
 "fT": "通货膨胀：你的钱明天值多少",
 "fMonto": "今天的钱",
 "fInfl": "年通胀率（%）",
 "fAnios": "年数",
 "fRes": "{n} 年后，{m} 只能买到今天 {r} 能买的东西。要不吃亏，你需要有 {x}。",
 "kT": "一次付清还是分期？",
 "kPrecio": "一次付清价格",
 "kCuota": "每期金额",
 "kN": "按月分期数",
 "kRes": "分期共付 {tot}：比一次付清多 {s}（多 {p}%）。隐含利率：年实际 {ea}%。",
 "kIgual": "分期与一次付清金额相同：没有隐藏利息。",
 "rT": "你的阅读路线",
 "rD": "根据你的数据和测验，现在最适合你读的 Ruta a la Cima Financiera 系列内容。",
 "rDim": "因为你最弱的维度是「{d}」。",
 "rNivel": "根据你在山上的层级：{n}。",
 "rPrueba": "因为测验第 {n} 题。",
 "rHab": "因为你在测验中对这一题回答了「否」：{h}",
 "rVacio": "至少记录一个月的收入和支出，或完成测验，你的路线就会出现在这里。"
}
L["ja"] = {
 "t": "金融リテラシー",
 "d": "知っていること、していること、そしてお金でどう決めるか。評価ではなく、あなたの出発点の写真です。",
 "pt": "Base financiera テスト",
 "pd": "12問：知っていることが9問、していることが3問。何も調べずに答えてください。回答は誰にも見えません。本を読み終えたら（または3か月後に）もう一度受けて、どれだけ登ったかを確かめましょう。",
 "nota": "学習用のツールで、科学的に検証された尺度ではありません。あなたの知能や人としての価値を測るものではありません。",
 "p1": "第1部：知っていること",
 "p2": "第2部：していること",
 "si": "はい",
 "no": "いいえ",
 "nose": "わからない",
 "calificar": "スコアを見る",
 "empezar": "テストを受ける",
 "repetir": "もう一度受ける",
 "inicial": "初回テスト",
 "final": "再テスト",
 "res": "12問中 {n}",
 "b0": "あなたは出発点にいます。Base financiera はあなたのための本です。",
 "b1": "土台はありますが、整理が必要です。",
 "b2": "土台はしっかりしています。磨きをかけて次の本へ進みましょう。",
 "sabes": "知っていること：9問中 {n}",
 "haces": "していること：3問中 {n}",
 "avance": "初回テストから {n} 上がりました。",
 "igual": "初回テストと同じです。",
 "bajo": "初回テストより {n} 少ないです。下の章を復習しましょう。",
 "correcta": "正解",
 "incorrecta": "正解：{r}",
 "q": [
  "普通預金口座に100ドルあり、金利は年2%だとします。5年間手をつけずにおくと、いくらになると思いますか？",
  "預金の金利が年1%、物価上昇率が年2%だとします。1年後、その口座のお金で買えるのは……",
  "正しいか誤りか？「1社だけの株を買うほうが、株式ファンドよりも通常は安全なリターンが得られる」",
  "コロンビアで2026年の最低賃金（$1,750,905）と交通手当を受け取る人は、毎月口座にいくら入りますか？",
  "次のうち、必要で変動する支出はどれですか？",
  "普通預金に$2,000,000、定期預金に$3,000,000あり、借金が$4,000,000あります。純資産はいくらですか？",
  "Base financiera によると、通勤にだけ使うバイクは……",
  "「アリの出費」とは……",
  "月15%の「gota a gota」ローンは、コロンビアの2026年12月の消費者ローンの上限金利（実効年率29.27%）と比べて……"
 ],
 "o": [
  [
   "102ドルより多い。",
   "ちょうど102ドル。",
   "102ドルより少ない。"
  ],
  [
   "今日より多い。",
   "今日と同じ。",
   "今日より少ない。"
  ],
  [
   "正しい。",
   "誤り。"
  ],
  [
   "$1,750,905。",
   "$1,859,928。",
   "$2,000,000。"
  ],
  [
   "家賃。",
   "食料品の買い物。",
   "使っていないサブスクリプション。"
  ],
  [
   "$9,000,000。",
   "$1,000,000。",
   "− $4,000,000。"
  ],
  [
   "負債：毎月ガソリン代、整備費、減価でお金が出ていく。",
   "売れるので資産。",
   "収入。"
  ],
  [
   "小さく繰り返す出費で、合計すると月に大きな負担になるもの。",
   "大きさに関係なく、不要な出費すべて。",
   "低所得の人だけがする出費。"
  ],
  [
   "安い。",
   "同じくらい。",
   "はるかに高い。"
  ]
 ],
 "x": [
  "利息があるとお金は増えます。年2%なら5年後には102ドルを超えます。利息にも利息がつくからです。",
  "物価がお金より速く上がれば、同じお金で買えるものは減ります。",
  "誤り：1社にすべてを入れるのは、多くの会社に分散するよりリスクが高いです。",
  "$1,750,905から健康保険と年金の8%を引き、交通手当$249,095を足します。",
  "食料品は必要で、月ごとに変わります。",
  "純資産＝資産−負債：$2,000,000 + $3,000,000 − $4,000,000 = $1,000,000。",
  "移動に使うだけなら負債です。収入を生むのに使えば（配達、運送）、資産になります。",
  "小さく、繰り返し、ほとんど見えない。月で合計すると重くなります。",
  "月15%は実効年率約435%で、上限金利のほぼ15倍です。"
 ],
 "h": [
  "先週いくら使ったか、$20,000程度の誤差で分かりますか？",
  "日常のお金とは別に、家庭の1か月分の基本的な支出以上を蓄えていますか？",
  "店のローンや家族からの借金も含め、すべての借金の毎月の返済額の合計を知っていますか？"
 ],
 "ct": "決めるための計算機",
 "cd": "買う前、署名する前に計算しましょう。",
 "hT": "何時間分の労働になる？",
 "hPrecio": "価格",
 "hIng": "月の手取り（税引き後）",
 "hHoras": "週の労働時間",
 "hRes": "{h}時間分の労働です：8時間労働で{d}日分。",
 "hNota": "あなたの1時間の価値は{v}です。",
 "cT": "ローンの本当のコスト",
 "cMonto": "借入額",
 "cCuota": "毎月の返済額",
 "cN": "返済回数",
 "cRes": "金利：月{m}%、実効年率{ea}%。総額{tot}を支払い、そのうち利息は{int}です。",
 "cUsura": "上限金利（実効年率{u}%）を超えています：違法か非正規の貸付です。借りないでください。",
 "cCaro": "実効年率20%を超えています：もっと安い選択肢を探しましょう。",
 "cOk": "健全な範囲です（実効年率20%以下）。",
 "iT": "複利",
 "iInicial": "初期の貯金",
 "iMensual": "毎月の積立",
 "iTasa": "実効年利回り（%）",
 "iAnios": "年数",
 "iRes": "最終的に{f}になります：積み立てたのは{a}、利息が{i}増やしました。",
 "fT": "インフレ：明日のあなたのお金の価値",
 "fMonto": "今日のお金",
 "fInfl": "年間インフレ率（%）",
 "fAnios": "年数",
 "fRes": "{n}年後、{m}で買えるのは今日の{r}分です。損をしないには{x}が必要です。",
 "kT": "一括払いか分割払いか？",
 "kPrecio": "一括払いの価格",
 "kCuota": "各回の支払額",
 "kN": "月払いの回数",
 "kRes": "分割では{tot}を支払います：一括より{s}多い（{p}%多い）。実質金利：実効年率{ea}%。",
 "kIgual": "分割でも一括と同じ金額です：隠れた利息はありません。",
 "rT": "あなたの読書ルート",
 "rD": "あなたの数字とテストに基づき、Ruta a la Cima Financiera シリーズで今読むとよいところ。",
 "rDim": "いちばん弱い領域が「{d}」だからです。",
 "rNivel": "山でのあなたのレベル：{n}。",
 "rPrueba": "テストの第{n}問のためです。",
 "rHab": "テストで次の質問に「いいえ」と答えたためです：{h}",
 "rVacio": "少なくとも1か月分の収入と支出を記録するか、テストを受けると、ここにルートが表示されます。"
}
L["ko"] = {
 "t": "금융 지능",
 "d": "당신이 아는 것, 하는 것, 그리고 돈으로 어떻게 결정하는지. 판단 없이: 출발점의 사진입니다.",
 "pt": "Base financiera 테스트",
 "pd": "12문항: 아는 것 9문항, 하는 것 3문항. 아무것도 찾아보지 말고 답하세요. 답은 아무도 보지 않습니다. 책을 다 읽은 뒤(또는 3개월 후) 다시 풀어 얼마나 올라갔는지 확인하세요.",
 "nota": "교육용 도구이며 과학적으로 검증된 척도가 아닙니다. 당신의 지능이나 사람으로서의 가치를 재지 않습니다.",
 "p1": "1부: 아는 것",
 "p2": "2부: 하는 것",
 "si": "예",
 "no": "아니요",
 "nose": "모르겠음",
 "calificar": "내 점수 보기",
 "empezar": "테스트 시작",
 "repetir": "다시 풀기",
 "inicial": "첫 테스트",
 "final": "재테스트",
 "res": "12점 중 {n}",
 "b0": "출발점에 있습니다. Base financiera는 당신을 위해 쓴 책입니다.",
 "b1": "기반은 있지만 정리가 필요합니다.",
 "b2": "기반이 탄탄합니다. 다듬고 다음 책으로 넘어가세요.",
 "sabes": "아는 것: 9점 중 {n}",
 "haces": "하는 것: 3점 중 {n}",
 "avance": "첫 테스트보다 {n}점 올랐습니다.",
 "igual": "첫 테스트와 같습니다.",
 "bajo": "첫 테스트보다 {n}점 낮습니다. 아래 장을 복습하세요.",
 "correcta": "정답",
 "incorrecta": "정답: {r}",
 "q": [
  "저축 계좌에 100달러가 있고 연 이자율이 2%라고 합시다. 5년 동안 손대지 않으면 얼마가 있을까요?",
  "저축 계좌 이자율이 연 1%이고 물가 상승률이 연 2%라고 합시다. 1년 뒤 그 계좌의 돈으로 살 수 있는 것은…",
  "참 또는 거짓? «한 회사의 주식만 사는 것이 보통 주식형 펀드보다 더 안전한 수익을 준다.»",
  "콜롬비아에서 2026년 최저임금($1,750,905)과 교통 보조금을 받는 사람은 매달 계좌로 얼마를 받나요?",
  "다음 중 필요하면서 변동하는 지출은?",
  "저축 계좌에 $2,000,000, 정기예금 $3,000,000이 있고 빚이 $4,000,000입니다. 순자산은 얼마인가요?",
  "Base financiera에 따르면 출퇴근에만 쓰는 오토바이는…",
  "«개미 지출»이란…",
  "월 15%를 받는 «gota a gota» 대출은 콜롬비아 2026년 12월 소비자 대출 법정 최고금리(실효 연 29.27%)와 비교하면…"
 ],
 "o": [
  [
   "102달러보다 많다.",
   "정확히 102달러.",
   "102달러보다 적다."
  ],
  [
   "오늘보다 많다.",
   "오늘과 같다.",
   "오늘보다 적다."
  ],
  [
   "참.",
   "거짓."
  ],
  [
   "$1,750,905.",
   "$1,859,928.",
   "$2,000,000."
  ],
  [
   "월세.",
   "장보기(식료품).",
   "쓰지 않는 구독."
  ],
  [
   "$9,000,000.",
   "$1,000,000.",
   "− $4,000,000."
  ],
  [
   "부채: 매달 기름값, 정비비, 감가상각으로 돈이 나간다.",
   "팔 수 있으니 자산.",
   "소득."
  ],
  [
   "작고 반복되는 지출로, 합치면 한 달에 큰 부담이 되는 것.",
   "크기와 상관없이 불필요한 모든 지출.",
   "저소득층만 하는 지출."
  ],
  [
   "더 싸다.",
   "비슷하다.",
   "훨씬 더 비싸다."
  ]
 ],
 "x": [
  "이자가 붙으면 돈은 늘어납니다. 연 2%면 5년 뒤 102달러를 넘습니다. 이자에도 이자가 붙기 때문입니다.",
  "물가가 돈보다 빨리 오르면 같은 돈으로 더 적게 삽니다.",
  "거짓: 한 회사에 모두 넣는 것은 여러 회사에 나누는 것보다 위험합니다.",
  "$1,750,905에서 건강보험·연금 8%를 빼고 교통 보조금 $249,095를 더합니다.",
  "식료품은 필요하고 달마다 바뀝니다.",
  "순자산 = 자산 − 부채: $2,000,000 + $3,000,000 − $4,000,000 = $1,000,000.",
  "이동에만 쓰면 부채입니다. 소득을 만드는 데 쓰면(배달, 운송) 자산이 됩니다.",
  "작고, 반복되고, 거의 보이지 않습니다. 한 달을 합치면 무겁습니다.",
  "월 15%는 실효 연 약 435%로, 법정 최고금리의 거의 15배입니다."
 ],
 "h": [
  "지난주에 얼마를 썼는지 $20,000 정도 오차로 알고 있나요?",
  "생활비와 별도로, 가정의 한 달 기본 지출 이상을 모아 두었나요?",
  "가게 할부와 가족에게 빌린 돈을 포함해 모든 빚의 월 상환액 합계를 알고 있나요?"
 ],
 "ct": "결정을 돕는 계산기",
 "cd": "사거나 서명하기 전에 계산해 보세요.",
 "hT": "몇 시간의 노동이 드나요?",
 "hPrecio": "가격",
 "hIng": "월 실수령액(세후)",
 "hHoras": "주당 근무 시간",
 "hRes": "{h}시간의 노동이 듭니다: 8시간 근무일로 {d}일.",
 "hNota": "당신의 한 시간은 {v}입니다.",
 "cT": "대출의 실제 비용",
 "cMonto": "대출 금액",
 "cCuota": "월 상환액",
 "cN": "상환 횟수",
 "cRes": "금리: 월 {m}%, 실효 연 {ea}%. 총 {tot}을 내며 그중 이자는 {int}입니다.",
 "cUsura": "법정 최고금리(실효 연 {u}%)를 넘습니다: 불법이거나 비공식 대출입니다. 받지 마세요.",
 "cCaro": "실효 연 20%보다 비쌉니다: 더 싼 방법을 찾으세요.",
 "cOk": "건전한 범위입니다(실효 연 20% 이하).",
 "iT": "복리",
 "iInicial": "초기 저축",
 "iMensual": "월 적립액",
 "iTasa": "실효 연수익률(%)",
 "iAnios": "연수",
 "iRes": "결국 {f}이 됩니다: 당신이 넣은 돈은 {a}, 이자가 더한 돈은 {i}.",
 "fT": "인플레이션: 내일 당신 돈의 가치",
 "fMonto": "오늘의 돈",
 "fInfl": "연 인플레이션(%)",
 "fAnios": "연수",
 "fRes": "{n}년 뒤 {m}로는 오늘 {r}로 살 수 있는 만큼만 삽니다. 손해 보지 않으려면 {x}이 필요합니다.",
 "kT": "일시불인가 할부인가?",
 "kPrecio": "일시불 가격",
 "kCuota": "회당 금액",
 "kN": "월 할부 횟수",
 "kRes": "할부로는 {tot}을 냅니다: 일시불보다 {s} 더({p}% 더). 내재 금리: 실효 연 {ea}%.",
 "kIgual": "할부도 일시불과 같은 금액입니다: 숨은 이자가 없습니다.",
 "rT": "당신의 읽기 경로",
 "rD": "당신의 숫자와 테스트에 따라 Ruta a la Cima Financiera 시리즈에서 지금 읽으면 좋은 부분.",
 "rDim": "가장 약한 영역이 «{d}»이기 때문입니다.",
 "rNivel": "산에서의 당신의 단계: {n}.",
 "rPrueba": "테스트 {n}번 문항 때문입니다.",
 "rHab": "테스트에서 다음에 «아니요»라고 답했기 때문입니다: {h}",
 "rVacio": "최소 한 달의 수입과 지출을 기록하거나 테스트를 풀면 여기에 경로가 나타납니다."
}
L["ar"] = {
 "t": "الذكاء المالي",
 "d": "ما تعرفه وما تفعله وكيف تقرّر بمالك. بلا أحكام: إنها صورة نقطة انطلاقك.",
 "pt": "اختبار Base financiera",
 "pd": "اثنا عشر سؤالًا: تسعة عمّا تعرفه وثلاثة عمّا تفعله. أجب دون أن تبحث عن شيء؛ لا أحد يرى إجاباتك. في نهاية الكتاب (أو بعد ثلاثة أشهر) أعده لترى كم صعدت.",
 "nota": "أداة تعليمية، وليست مقياسًا مُحقَّقًا علميًا. لا تقيس ذكاءك ولا قيمتك كإنسان.",
 "p1": "الجزء الأول: ما تعرفه",
 "p2": "الجزء الثاني: ما تفعله",
 "si": "نعم",
 "no": "لا",
 "nose": "لا أعرف",
 "calificar": "عرض نتيجتي",
 "empezar": "ابدأ الاختبار",
 "repetir": "أعده",
 "inicial": "الاختبار الأول",
 "final": "الإعادة",
 "res": "{n} من 12",
 "b0": "أنت عند نقطة الانطلاق: كتاب Base financiera مكتوب من أجلك.",
 "b1": "لديك أساس يحتاج إلى ترتيب.",
 "b2": "أساسك متين: حسّنه وانتقل إلى الكتب التالية.",
 "sabes": "ما تعرفه: {n} من 9",
 "haces": "ما تفعله: {n} من 3",
 "avance": "صعدت {n} منذ اختبارك الأول.",
 "igual": "مثل اختبارك الأول.",
 "bajo": "أقل بـ {n} من اختبارك الأول: راجع الفصول أدناه.",
 "correcta": "صحيح",
 "incorrecta": "الصحيح: {r}",
 "q": [
  "لنفترض أن لديك 100 دولار في حساب توفير بفائدة 2٪ سنويًا. إذا تركت المال خمس سنوات دون أن تلمسه، كم تظن أنه سيصبح؟",
  "تخيّل أن حساب التوفير يمنحك 1٪ سنويًا وأن التضخم 2٪ سنويًا. بعد سنة، بمال هذا الحساب ستتمكن من شراء…",
  "صح أم خطأ؟ «شراء أسهم شركة واحدة يعطي عادةً عائدًا أكثر أمانًا من صندوق أسهم».",
  "شخص في كولومبيا يتقاضى الحد الأدنى للأجور لعام 2026 (1,750,905$) مع بدل النقل، كم يصل إلى حسابه شهريًا؟",
  "أيّ هذه المصاريف ضروري ومتغيّر؟",
  "لديك 2,000,000$ في حساب التوفير ووديعة لأجل بقيمة 3,000,000$، وعليك دين 4,000,000$. ما صافي ثروتك؟",
  "بحسب Base financiera، الدراجة النارية التي تستخدمها فقط للذهاب إلى العمل هي…",
  "«مصروف النملة» هو…",
  "قرض «gota a gota» بفائدة 15٪ شهريًا، مقارنةً بسقف الربا في كولومبيا لقروض الاستهلاك في ديسمبر 2026 (29.27٪ فعليًا سنويًا)، هو…"
 ],
 "o": [
  [
   "أكثر من 102 دولار.",
   "102 دولار بالضبط.",
   "أقل من 102 دولار."
  ],
  [
   "أكثر من اليوم.",
   "مثل اليوم.",
   "أقل من اليوم."
  ],
  [
   "صح.",
   "خطأ."
  ],
  [
   "1,750,905$.",
   "1,859,928$.",
   "2,000,000$."
  ],
  [
   "الإيجار.",
   "مشتريات البقالة.",
   "اشتراك لا تستخدمه."
  ],
  [
   "9,000,000$.",
   "1,000,000$.",
   "− 4,000,000$."
  ],
  [
   "خصم: كل شهر تأخذ منك مالًا للوقود والصيانة والاستهلاك.",
   "أصل، لأنك تستطيع بيعها.",
   "دخل."
  ],
  [
   "مصروف صغير متكرر يثقل الشهر حين يُجمع.",
   "أي مصروف غير ضروري مهما كان حجمه.",
   "مصروف لا يقوم به إلا ذوو الدخل المنخفض."
  ],
  [
   "أرخص.",
   "مشابه.",
   "أغلى بكثير جدًا."
  ]
 ],
 "x": [
  "مع الفائدة ينمو المال: بنسبة 2٪ سنويًا سيكون بعد خمس سنوات أكثر من 102 دولار، لأن الفائدة تكسب فائدة أيضًا.",
  "إذا ارتفعت الأسعار أسرع من مالك، فإن المال نفسه يشتري أقل.",
  "خطأ: وضع كل شيء في شركة واحدة أخطر من توزيعه على شركات كثيرة.",
  "1,750,905$ ناقص 8٪ للصحة والتقاعد، زائد 249,095$ بدل نقل.",
  "البقالة ضرورية وتتغير من شهر لآخر.",
  "صافي الثروة = الأصول − الخصوم: 2,000,000$ + 3,000,000$ − 4,000,000$ = 1,000,000$.",
  "إذا كنت تستخدمها للتنقل فقط فهي خصم. وإذا استخدمتها لكسب الدخل (التوصيل، النقل) تصبح أصلًا.",
  "صغير ومتكرر وشبه خفيّ: مجموعه في الشهر ثقيل.",
  "15٪ شهريًا تعادل نحو 435٪ فعليًا سنويًا، أي قرابة خمسة عشر ضعف سقف الربا."
 ],
 "h": [
  "هل تعرف، بهامش نحو 20,000$، كم أنفقت الأسبوع الماضي؟",
  "هل لديك مدّخر، منفصل عن مال الحياة اليومية، يساوي على الأقل ما ينفقه بيتك على الأساسيات في شهر؟",
  "هل تعرف مجموع أقساط ديونك كلها شهريًا، بما فيها التقسيط في المتاجر والقروض من العائلة؟"
 ],
 "ct": "حاسبات تساعدك على القرار",
 "cd": "قبل أن تشتري أو توقّع، احسبها.",
 "hT": "كم ساعة عمل تكلّف؟",
 "hPrecio": "السعر",
 "hIng": "ما يبقى لك شهريًا (بعد الضرائب)",
 "hHoras": "ساعات العمل في الأسبوع",
 "hRes": "تكلّفك {h} ساعة عمل: {d} يوم عمل من 8 ساعات.",
 "hNota": "قيمة ساعتك {v}.",
 "cT": "التكلفة الحقيقية للقرض",
 "cMonto": "المبلغ المقترض",
 "cCuota": "القسط الشهري",
 "cN": "عدد الأقساط",
 "cRes": "الفائدة: {m}٪ شهريًا، أي {ea}٪ فعليًا سنويًا. تدفع إجمالًا {tot}: منها {int} فوائد.",
 "cUsura": "أعلى من سقف الربا ({u}٪ فعليًا سنويًا): غير قانوني أو قرض غير رسمي. لا تأخذه.",
 "cCaro": "أغلى من 20٪ فعليًا سنويًا: ابحث عن خيار أرخص.",
 "cOk": "ضمن النطاق الصحي (20٪ فعليًا سنويًا أو أقل).",
 "iT": "الفائدة المركّبة",
 "iInicial": "الادخار الأولي",
 "iMensual": "المساهمة الشهرية",
 "iTasa": "العائد الفعلي السنوي (٪)",
 "iAnios": "السنوات",
 "iRes": "في النهاية سيكون لديك {f}: ساهمت بـ {a} وأضافت الفائدة {i}.",
 "fT": "التضخم: كم يساوي مالك غدًا",
 "fMonto": "مال اليوم",
 "fInfl": "التضخم السنوي (٪)",
 "fAnios": "السنوات",
 "fRes": "بعد {n} سنوات، سيشتري {m} ما يشتريه {r} اليوم. كي لا تخسر، ستحتاج إلى {x}.",
 "kT": "نقدًا أم بالتقسيط؟",
 "kPrecio": "السعر نقدًا",
 "kCuota": "قيمة كل قسط",
 "kN": "عدد الأقساط الشهرية",
 "kRes": "بالتقسيط تدفع {tot}: أكثر من النقد بـ {s} (أكثر بـ {p}٪). الفائدة الضمنية: {ea}٪ فعليًا سنويًا.",
 "kIgual": "بالتقسيط تدفع مثل النقد: لا فائدة مخفية.",
 "rT": "مسار قراءتك",
 "rD": "ما يناسبك قراءته الآن في سلسلة Ruta a la Cima Financiera، بحسب أرقامك واختبارك.",
 "rDim": "لأن أضعف أبعادك هو «{d}».",
 "rNivel": "بحسب مستواك على الجبل: {n}.",
 "rPrueba": "بسبب السؤال {n} في الاختبار.",
 "rHab": "لأنك أجبت «لا» في الاختبار على: {h}",
 "rVacio": "سجّل شهرًا واحدًا على الأقل من الدخل والمصاريف، أو أجرِ الاختبار، وسيظهر مسارك هنا."
}
L["hi"] = {
 "t": "वित्तीय बुद्धिमत्ता",
 "d": "आप क्या जानते हैं, क्या करते हैं और अपने पैसे से कैसे फ़ैसले लेते हैं। कोई निर्णय नहीं: यह आपके शुरुआती बिंदु की तस्वीर है।",
 "pt": "Base financiera परीक्षा",
 "pd": "बारह प्रश्न: नौ इस बारे में कि आप क्या जानते हैं और तीन इस बारे में कि आप क्या करते हैं। कुछ खोजे बिना उत्तर दें; आपके उत्तर कोई नहीं देखता। किताब के अंत में (या तीन महीने बाद) इसे दोहराएँ और देखें कि आप कितना ऊपर चढ़े।",
 "nota": "यह एक शैक्षिक साधन है, वैज्ञानिक रूप से प्रमाणित माप नहीं। यह आपकी बुद्धि या एक इंसान के रूप में आपका मूल्य नहीं मापता।",
 "p1": "पहला भाग: आप क्या जानते हैं",
 "p2": "दूसरा भाग: आप क्या करते हैं",
 "si": "हाँ",
 "no": "नहीं",
 "nose": "पता नहीं",
 "calificar": "मेरा स्कोर देखें",
 "empezar": "परीक्षा दें",
 "repetir": "फिर से दें",
 "inicial": "पहली परीक्षा",
 "final": "दोहराव",
 "res": "12 में से {n}",
 "b0": "आप शुरुआती बिंदु पर हैं: Base financiera किताब आपके लिए लिखी गई है।",
 "b1": "आपकी नींव है, पर उसे व्यवस्थित करना होगा।",
 "b2": "आपकी नींव मज़बूत है: उसे निखारें और अगली किताबों पर जाएँ।",
 "sabes": "आप जानते हैं: 9 में से {n}",
 "haces": "आप करते हैं: 3 में से {n}",
 "avance": "पहली परीक्षा से आप {n} ऊपर चढ़े।",
 "igual": "पहली परीक्षा जितना ही।",
 "bajo": "पहली परीक्षा से {n} कम: नीचे के अध्याय दोहराएँ।",
 "correcta": "सही",
 "incorrecta": "सही उत्तर: {r}",
 "q": [
  "मान लीजिए आपके बचत खाते में 100 डॉलर हैं और ब्याज दर 2% सालाना है। अगर आप पाँच साल तक पैसे को नहीं छूते, तो आपके पास कितना होगा?",
  "मान लीजिए आपके बचत खाते की ब्याज दर 1% सालाना है और महँगाई 2% सालाना है। एक साल बाद उस खाते के पैसे से आप खरीद पाएँगे…",
  "सही या ग़लत? «एक ही कंपनी के शेयर खरीदना आम तौर पर शेयर फ़ंड से ज़्यादा सुरक्षित रिटर्न देता है।»",
  "कोलंबिया में 2026 का न्यूनतम वेतन ($1,750,905) और परिवहन भत्ता पाने वाले व्यक्ति के खाते में हर महीने कितना आता है?",
  "इनमें से कौन-सा खर्च ज़रूरी और परिवर्तनशील है?",
  "आपके बचत खाते में $2,000,000 और $3,000,000 की सावधि जमा है, और आप पर $4,000,000 का कर्ज़ है। आपकी शुद्ध संपत्ति कितनी है?",
  "Base financiera के अनुसार, केवल काम पर जाने के लिए इस्तेमाल की जाने वाली मोटरसाइकिल है…",
  "«चींटी खर्च» है…",
  "15% मासिक लेने वाला «gota a gota» कर्ज़, कोलंबिया की दिसंबर 2026 की उपभोक्ता ऋण की सूदखोरी सीमा (29.27% प्रभावी वार्षिक) की तुलना में…"
 ],
 "o": [
  [
   "102 डॉलर से ज़्यादा।",
   "ठीक 102 डॉलर।",
   "102 डॉलर से कम।"
  ],
  [
   "आज से ज़्यादा।",
   "आज जितना।",
   "आज से कम।"
  ],
  [
   "सही।",
   "ग़लत।"
  ],
  [
   "$1,750,905।",
   "$1,859,928।",
   "$2,000,000।"
  ],
  [
   "किराया।",
   "किराने का सामान।",
   "एक सदस्यता जिसका आप उपयोग नहीं करते।"
  ],
  [
   "$9,000,000।",
   "$1,000,000।",
   "− $4,000,000।"
  ],
  [
   "एक देनदारी: हर महीने पेट्रोल, रखरखाव और मूल्यह्रास में पैसा लेती है।",
   "एक संपत्ति, क्योंकि आप इसे बेच सकते हैं।",
   "आय।"
  ],
  [
   "एक छोटा, बार-बार होने वाला खर्च जो जुड़कर महीने में भारी पड़ता है।",
   "कोई भी अनावश्यक खर्च, चाहे कितना भी बड़ा हो।",
   "ऐसा खर्च जो केवल कम आय वाले लोग करते हैं।"
  ],
  [
   "सस्ता।",
   "लगभग बराबर।",
   "बहुत ज़्यादा महँगा।"
  ]
 ],
 "x": [
  "ब्याज से पैसा बढ़ता है: 2% सालाना पर पाँच साल बाद 102 डॉलर से ज़्यादा होंगे, क्योंकि ब्याज पर भी ब्याज मिलता है।",
  "अगर कीमतें आपके पैसे से तेज़ बढ़ें, तो उतने ही पैसे में कम खरीदते हैं।",
  "ग़लत: सब कुछ एक कंपनी में लगाना कई कंपनियों में बाँटने से ज़्यादा जोखिम भरा है।",
  "$1,750,905 में से स्वास्थ्य और पेंशन का 8% घटाएँ, और $249,095 परिवहन भत्ता जोड़ें।",
  "किराने का सामान ज़रूरी है और हर महीने बदलता है।",
  "शुद्ध संपत्ति = संपत्तियाँ − देनदारियाँ: $2,000,000 + $3,000,000 − $4,000,000 = $1,000,000।",
  "अगर आप इसे सिर्फ़ आने-जाने के लिए इस्तेमाल करते हैं, तो यह देनदारी है। अगर इससे कमाई करते हैं (डिलीवरी, परिवहन), तो यह संपत्ति बन जाती है।",
  "छोटा, बार-बार और लगभग अदृश्य: महीने भर जुड़कर भारी पड़ता है।",
  "15% मासिक लगभग 435% प्रभावी वार्षिक है, सूदखोरी सीमा का लगभग पंद्रह गुना।"
 ],
 "h": [
  "क्या आप जानते हैं, लगभग $20,000 के अंतर के साथ, कि पिछले हफ़्ते आपने कितना खर्च किया?",
  "क्या आपने रोज़ के पैसे से अलग, कम से कम उतना बचाकर रखा है जितना आपका घर एक महीने में ज़रूरी चीज़ों पर खर्च करता है?",
  "क्या आप जानते हैं कि दुकान की किस्तों और परिवार से लिए उधार सहित आपके सभी कर्ज़ों की मासिक किस्तें कुल कितनी हैं?"
 ],
 "ct": "फ़ैसला लेने के कैलकुलेटर",
 "cd": "खरीदने या हस्ताक्षर करने से पहले हिसाब लगाएँ।",
 "hT": "इसमें कितने घंटे का काम लगता है?",
 "hPrecio": "कीमत",
 "hIng": "हर महीने हाथ में आने वाली आय (कर के बाद)",
 "hHoras": "हफ़्ते में काम के घंटे",
 "hRes": "इसकी कीमत {h} घंटे का काम है: 8 घंटे के {d} दिन।",
 "hNota": "आपके एक घंटे की कीमत {v} है।",
 "cT": "कर्ज़ की असली लागत",
 "cMonto": "उधार राशि",
 "cCuota": "मासिक किस्त",
 "cN": "किस्तों की संख्या",
 "cRes": "दर: {m}% मासिक, यानी {ea}% प्रभावी वार्षिक। आप कुल {tot} चुकाते हैं: {int} ब्याज।",
 "cUsura": "यह सूदखोरी सीमा ({u}% प्रभावी वार्षिक) से ऊपर है: अवैध या अनौपचारिक कर्ज़। इसे न लें।",
 "cCaro": "यह 20% प्रभावी वार्षिक से महँगा है: सस्ता विकल्प खोजें।",
 "cOk": "यह स्वस्थ सीमा में है (20% प्रभावी वार्षिक या कम)।",
 "iT": "चक्रवृद्धि ब्याज",
 "iInicial": "शुरुआती बचत",
 "iMensual": "मासिक योगदान",
 "iTasa": "प्रभावी वार्षिक रिटर्न (%)",
 "iAnios": "वर्ष",
 "iRes": "अंत में आपके पास {f} होंगे: आपने {a} डाले और ब्याज ने {i} जोड़े।",
 "fT": "महँगाई: कल आपके पैसे की कीमत",
 "fMonto": "आज का पैसा",
 "fInfl": "वार्षिक महँगाई (%)",
 "fAnios": "वर्ष",
 "fRes": "{n} साल बाद {m} से उतना ही खरीद पाएँगे जितना आज {r} से। नुकसान से बचने के लिए आपको {x} चाहिए।",
 "kT": "नकद या किस्तों में?",
 "kPrecio": "नकद कीमत",
 "kCuota": "हर किस्त की राशि",
 "kN": "मासिक किस्तों की संख्या",
 "kRes": "किस्तों में आप {tot} चुकाते हैं: नकद से {s} ज़्यादा ({p}% ज़्यादा)। अंतर्निहित दर: {ea}% प्रभावी वार्षिक।",
 "kIgual": "किस्तों में भी नकद जितना ही: कोई छिपा ब्याज नहीं।",
 "rT": "आपका पठन मार्ग",
 "rD": "आपके आँकड़ों और परीक्षा के आधार पर Ruta a la Cima Financiera शृंखला में अभी क्या पढ़ना ठीक रहेगा।",
 "rDim": "क्योंकि आपका सबसे कमज़ोर आयाम «{d}» है।",
 "rNivel": "पहाड़ पर आपके स्तर के कारण: {n}।",
 "rPrueba": "परीक्षा के प्रश्न {n} के कारण।",
 "rHab": "क्योंकि परीक्षा में आपने इसका उत्तर «नहीं» दिया: {h}",
 "rVacio": "कम से कम एक महीने की आय और खर्च दर्ज करें, या परीक्षा दें, और आपका मार्ग यहाँ दिखेगा।"
}
L["ru"] = {
 "t": "Финансовый интеллект",
 "d": "Что вы знаете, что делаете и как принимаете решения о деньгах. Без оценок: это снимок вашей отправной точки.",
 "pt": "Тест Base financiera",
 "pd": "Двенадцать вопросов: девять о том, что вы знаете, и три о том, что вы делаете. Отвечайте, ничего не ища; ваши ответы никто не видит. В конце книги (или через три месяца) пройдите его снова и посмотрите, насколько вы поднялись.",
 "nota": "Учебный инструмент, а не научно проверенная методика. Он не измеряет ни ваш интеллект, ни вашу ценность как человека.",
 "p1": "Часть первая: что вы знаете",
 "p2": "Часть вторая: что вы делаете",
 "si": "Да",
 "no": "Нет",
 "nose": "Не знаю",
 "calificar": "Мой результат",
 "empezar": "Пройти тест",
 "repetir": "Пройти снова",
 "inicial": "Первый тест",
 "final": "Повтор",
 "res": "{n} из 12",
 "b0": "Вы в начальной точке: книга Base financiera написана для вас.",
 "b1": "У вас есть основа, которую нужно упорядочить.",
 "b2": "Ваша основа прочная: отточите её и переходите к следующим книгам.",
 "sabes": "Что вы знаете: {n} из 9",
 "haces": "Что вы делаете: {n} из 3",
 "avance": "Вы поднялись на {n} со времени первого теста.",
 "igual": "Так же, как в первом тесте.",
 "bajo": "На {n} меньше, чем в первом тесте: перечитайте главы ниже.",
 "correcta": "Верно",
 "incorrecta": "Правильно: {r}",
 "q": [
  "Допустим, у вас на сберегательном счёте 100 долларов под 2 % годовых. Если не трогать деньги пять лет, сколько, по-вашему, у вас будет?",
  "Представьте, что ваш сберегательный счёт приносит 1 % годовых, а инфляция — 2 % в год. Через год на деньги с этого счёта вы сможете купить…",
  "Верно или неверно? «Покупка акций одной компании обычно даёт более надёжный доход, чем фонд акций».",
  "Человек в Колумбии с минимальной зарплатой 2026 года ($1 750 905) и транспортной надбавкой — сколько он получает на счёт каждый месяц?",
  "Какой из этих расходов необходимый и переменный?",
  "У вас $2 000 000 на сберегательном счёте и срочный вклад на $3 000 000, а долг — $4 000 000. Каков ваш чистый капитал?",
  "Согласно Base financiera, мотоцикл, на котором вы ездите только на работу, — это…",
  "«Расход-муравей» — это…",
  "Заём «gota a gota» под 15 % в месяц по сравнению с колумбийским пределом ростовщичества по потребкредитам на декабрь 2026 года (29,27 % эффективных годовых)…"
 ],
 "o": [
  [
   "Больше 102 долларов.",
   "Ровно 102 доллара.",
   "Меньше 102 долларов."
  ],
  [
   "больше, чем сегодня.",
   "столько же, сколько сегодня.",
   "меньше, чем сегодня."
  ],
  [
   "Верно.",
   "Неверно."
  ],
  [
   "$1 750 905.",
   "$1 859 928.",
   "$2 000 000."
  ],
  [
   "Аренда.",
   "Покупка продуктов.",
   "Подписка, которой вы не пользуетесь."
  ],
  [
   "$9 000 000.",
   "$1 000 000.",
   "− $4 000 000."
  ],
  [
   "обязательство: каждый месяц он забирает деньги на бензин, обслуживание и износ.",
   "актив, потому что его можно продать.",
   "доход."
  ],
  [
   "Небольшая повторяющаяся трата, которая в сумме сильно бьёт по месяцу.",
   "Любая ненужная трата, независимо от размера.",
   "Трата, которую делают только люди с низким доходом."
  ],
  [
   "дешевле.",
   "примерно такой же.",
   "намного дороже."
  ]
 ],
 "x": [
  "С процентами деньги растут: при 2 % годовых через пять лет будет больше 102 долларов, потому что проценты тоже приносят проценты.",
  "Если цены растут быстрее ваших денег, на те же деньги вы купите меньше.",
  "Неверно: вкладывать всё в одну компанию рискованнее, чем распределять между многими.",
  "$1 750 905 минус 8 % на здоровье и пенсию плюс $249 095 транспортной надбавки.",
  "Продукты необходимы и меняются от месяца к месяцу.",
  "Чистый капитал = активы − обязательства: $2 000 000 + $3 000 000 − $4 000 000 = $1 000 000.",
  "Если вы только ездите на нём, это обязательство. Если он приносит доход (доставка, перевозки), он становится активом.",
  "Маленькая, повторяющаяся и почти невидимая: за месяц набегает много.",
  "15 % в месяц — это около 435 % эффективных годовых, почти в пятнадцать раз выше предела."
 ],
 "h": [
  "Знаете ли вы с точностью примерно до $20 000, сколько потратили на прошлой неделе?",
  "Есть ли у вас отложенные отдельно от повседневных денег средства — хотя бы столько, сколько ваш дом тратит на самое необходимое за месяц?",
  "Знаете ли вы, сколько в месяц составляют все платежи по вашим долгам, включая рассрочки в магазинах и займы у родных?"
 ],
 "ct": "Калькуляторы для решений",
 "cd": "Прежде чем купить или подписать, посчитайте.",
 "hT": "Сколько часов работы это стоит?",
 "hPrecio": "Цена",
 "hIng": "Что остаётся в месяц (после налогов)",
 "hHoras": "Рабочих часов в неделю",
 "hRes": "Это стоит {h} часов работы: {d} рабочих дней по 8 часов.",
 "hNota": "Ваш час стоит {v}.",
 "cT": "Реальная стоимость кредита",
 "cMonto": "Сумма займа",
 "cCuota": "Ежемесячный платёж",
 "cN": "Число платежей",
 "cRes": "Ставка: {m} % в месяц, то есть {ea} % эффективных годовых. Всего вы платите {tot}, из них {int} — проценты.",
 "cUsura": "Выше предела ростовщичества ({u} % эфф. год.): это незаконно или неформальный заём. Не берите его.",
 "cCaro": "Дороже 20 % эфф. год.: поищите вариант дешевле.",
 "cOk": "В здоровом диапазоне (20 % эфф. год. или меньше).",
 "iT": "Сложный процент",
 "iInicial": "Начальные сбережения",
 "iMensual": "Ежемесячный взнос",
 "iTasa": "Эффективная годовая доходность (%)",
 "iAnios": "Лет",
 "iRes": "В итоге у вас было бы {f}: вы внесли {a}, а проценты добавили {i}.",
 "fT": "Инфляция: сколько ваши деньги будут стоить завтра",
 "fMonto": "Деньги сегодня",
 "fInfl": "Годовая инфляция (%)",
 "fAnios": "Лет",
 "fRes": "Через {n} лет на {m} можно будет купить столько же, сколько сегодня на {r}. Чтобы не потерять, вам понадобится {x}.",
 "kT": "Сразу или в рассрочку?",
 "kPrecio": "Цена при оплате сразу",
 "kCuota": "Размер каждого платежа",
 "kN": "Число ежемесячных платежей",
 "kRes": "В рассрочку вы платите {tot}: на {s} больше, чем сразу (на {p} % больше). Скрытая ставка: {ea} % эффективных годовых.",
 "kIgual": "В рассрочку вы платите столько же, сколько сразу: скрытых процентов нет.",
 "rT": "Ваш маршрут чтения",
 "rD": "Что стоит прочитать сейчас в серии Ruta a la Cima Financiera по вашим цифрам и тесту.",
 "rDim": "Потому что ваше самое слабое измерение — «{d}».",
 "rNivel": "По вашему уровню на горе: {n}.",
 "rPrueba": "Из-за вопроса {n} теста.",
 "rHab": "Потому что в тесте вы ответили «нет» на: {h}",
 "rVacio": "Запишите хотя бы один месяц доходов и расходов или пройдите тест, и здесь появится ваш маршрут."
}

if __name__ == "__main__":
    os.makedirs(R, exist_ok=True)
    base = L["es"]
    for k, d in L.items():
        falta = set(base) - set(d)
        assert not falta, (k, falta)
        for c in ("q", "o", "x"): assert len(d[c]) == 9, (k, c)
        assert len(d["h"]) == 3, k
        for i, op in enumerate(d["o"]): assert len(op) == len(base["o"][i]), (k, i)
        d = dict(d); d["ok"] = OK; d["ref"] = REF; d["ruta"] = RUTA
        with open(os.path.join(R, k + ".json"), "w", encoding="utf-8") as f:
            json.dump(d, f, ensure_ascii=False, indent=0)
        if k == "es":
            with open(W, "w", encoding="utf-8") as f:
                f.write("/* Generado por tools/intel_textos.py: no editar a mano. */\nwindow.INTEL = " + json.dumps(d, ensure_ascii=False) + ";\n")
    # El título también como cadena de Android (riel, migas y fases); ios_textos.py lo lleva al iPhone
    import re
    for k, d in L.items():
        p = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "res", "values" if k == "es" else f"values-{k}", "strings.xml")
        x = open(p, encoding="utf-8").read(); v = d["t"].replace("'", "\\'")
        linea = f'    <string name="intel_titulo">{v}</string>'
        x = re.sub(r'    <string name="intel_titulo">.*?</string>', lambda _: linea, x) if 'name="intel_titulo"' in x else x.replace("</resources>", linea + "\n</resources>", 1)
        open(p, "w", encoding="utf-8").write(x)
    print("intel:", len(L), "idiomas")

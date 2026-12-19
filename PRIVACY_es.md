# Política de privacidad de Alarmanac

Última actualización: 19/12/2026. El texto de referencia es el inglés de
[PRIVACY.md](PRIVACY.md); esta es la traducción al español.

## En resumen

Alarmanac no recopila, no guarda en servidores, no comparte ni vende datos
personales. La app no tiene permiso de acceso a internet, así que no puede enviar
datos a ninguna parte. No hay anuncios, ni estadísticas de uso, ni cuentas.

## Datos que la app usa en tu teléfono

| Dato | Para qué | ¿Se guarda? | ¿Se comparte? |
|---|---|---|---|
| Tus alarmas (hora, días de repetición, etiqueta, lectura de eventos sí/no, sonido elegido, volumen gradual, vibración, color) | Para sonar a la hora correcta, tal como las configuraste | Sí, solo en el almacenamiento privado de la app en tu teléfono | No |
| Las opciones de la app (formato de hora, tema, calendarios que no se leen) | Para mostrar la app y leer los calendarios como elegiste; los calendarios se guardan como números internos, no por su nombre | Sí, solo en tu teléfono | No |
| La lista de calendarios de tu teléfono (nombre, cuenta, color) | Para que elijas qué calendarios se leen | No: se lee mientras la pantalla de opciones está abierta | No |
| Los eventos de hoy (título, hora de inicio y de fin) | Para leerlos en voz alta después de apagar una alarma con la lectura de eventos activada | No: se leen cuando hace falta y solo se mantienen en memoria mientras se pronuncian | No |

El acceso al calendario (`READ_CALENDAR`) se pide solo la primera vez que activas la
lectura de eventos o tocas "Permitir acceso" en la elección de calendarios. Puedes
rechazarlo o revocarlo en cualquier momento: las alarmas siguen funcionando sin él.

La lectura usa el motor de texto a voz instalado en tu teléfono. El texto de los
eventos se pasa a ese motor en el dispositivo; cómo trata el texto depende de su
proveedor.

## Copias de seguridad

Tus alarmas y opciones pueden incluirse en la copia de seguridad de Android de tu
teléfono, si la activaste en los ajustes del sistema. Los eventos del calendario
nunca forman parte de ella.

## Informes de errores

"Informar de un error" en la app solo abre una página de GitHub en tu navegador. El
formulario se rellena con la versión de la app, la versión de Android, el modelo del
teléfono y el idioma de la app, y no se envía nada hasta que lo envíes tú en GitHub,
según la política de privacidad de GitHub.

Si la app se cierra por un error, guarda en tu teléfono un breve informe del error
(versión de la app y de Android, modelo del teléfono, idioma de la app y detalles
técnicos del error; ningún dato del calendario ni ninguna etiqueta de alarma). No
forma parte de las copias de seguridad. En el siguiente inicio la app pregunta si
quieres enviarlo: por correo, con tu propia app de correo, o en GitHub, en tu
navegador. Puedes leerlo y cambiarlo antes de enviarlo. "No, gracias" lo borra, y un
informe de más de 30 días se borra sin preguntar. No se envía nada automáticamente.

## Menores

La app no está dirigida a niños y no recopila datos de nadie.

## Cambios

Los cambios de esta política se ven en el historial del repositorio y en las
novedades de la app.

## Contacto

Escribe a <alarmanac@gmail.com> o abre una incidencia en
<https://github.com/Alarmanac/Alarmanac/issues>.

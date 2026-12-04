## Reparto con Codex

Claude entiende el problema, planea, decide la arquitectura y revisa lo que vuelve.

A Codex van la construcción repetitiva, los refactors grandes y los errores atorados. El pase lo hace Claude por su cuenta, sin esperar a que yo lo pida.

Para mirar sin tocar nada, /codex:review. Para que además lo arregle, /codex:rescue.

Nada de lo que vuelve de Codex se da por bueno sin revisión. Claude me cuenta qué le pidió y qué volvió.

Si Codex falla dos veces en la misma tarea, la tarea vuelve a Claude. No hay tercer intento.

## Web, Android y iPhone siempre juntos

Todo lo que se cambie en la web (`web/`) se lleva en el mismo trabajo a la app Android (`app/`) y a la de iPhone (`ios/`), sin esperar a que Brian lo pida. Lo mismo al revés: un cambio en una app va también a la otra y a la web. Los textos compartidos de los informes viven en `app/src/main/assets/informe/` (12 idiomas) y los leen las dos apps.

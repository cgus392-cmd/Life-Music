import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import { defineConfig, type Plugin } from "vite";
import react from "@vitejs/plugin-react";

// La Sala vive en lifemusic.app/equipo. La API la atiende el Worker lifemusic-equipo en /equipo/api.
// En local, la API es `wrangler dev` del Worker (puerto 8787) con su D1 local: ninguna prueba toca datos reales.
// El build va directo a web/equipo (bloque 9, 09-12): vacía la carpeta y la Sala vieja (/equipo/anterior/) ya no
// existe. Lo sube `wrangler pages deploy web`, solo con «sube» de CG (ficha, decisión 3).

// Solo en desarrollo (no existe en el build): /equipo/__prueba/entrar?como=duenio|supervisor|operaciones
// pone la cookie de una sesión de PRUEBA abierta antes con `node equipo/scripts/sesion-local.mjs <rol>`.
function sesionDePrueba(): Plugin {
  return {
    name: "sala-sesion-de-prueba",
    apply: "serve",
    configureServer(servidor) {
      servidor.middlewares.use("/equipo/__prueba/entrar", (req, res) => {
        const como = new URL(req.url ?? "", "http://x").searchParams.get("como") ?? "";
        if (!["duenio", "supervisor", "operaciones"].includes(como)) {
          res.statusCode = 400;
          res.end("como=duenio|supervisor|operaciones");
          return;
        }
        let token = "";
        try {
          token = readFileSync(fileURLToPath(new URL(`../equipo/.wrangler/sesion-local-${como}.txt`, import.meta.url)), "utf8").trim();
        } catch {
          res.statusCode = 404;
          res.end(`Primero: node equipo/scripts/sesion-local.mjs ${como}`);
          return;
        }
        res.statusCode = 302;
        res.setHeader("set-cookie", `__Host-lm_equipo=${token}; Path=/; Secure; HttpOnly; SameSite=Strict; Max-Age=86400`);
        res.setHeader("location", "/equipo/");
        res.end();
      });
      servidor.middlewares.use("/equipo/__prueba/salir", (_req, res) => {
        res.statusCode = 302;
        res.setHeader("set-cookie", "__Host-lm_equipo=; Path=/; Secure; HttpOnly; SameSite=Strict; Max-Age=0");
        res.setHeader("location", "/equipo/");
        res.end();
      });
    },
  };
}

export default defineConfig({
  base: "/equipo/",
  plugins: [react(), sesionDePrueba()],
  server: {
    port: 5180,
    strictPort: true,
    // changeOrigin: con la ruta de lifemusic.app en wrangler.toml, `wrangler dev` reescribe el Origin cuando
    // coincide con el Host; el Worker lo veía ajeno y respondía 403 «origen». El Origin del navegador no cambia.
    proxy: { "/equipo/api": { target: "http://127.0.0.1:8787", changeOrigin: true } },
  },
  // `npm run vista`: el build con la misma CSP que sirve web/_headers para /equipo (bloque 8: nada en línea).
  preview: {
    port: 5181,
    strictPort: true,
    headers: {
      "Content-Security-Policy":
        "default-src 'self'; script-src 'self'; style-src 'self'; font-src 'self'; img-src 'self' data: blob:; connect-src 'self'; frame-ancestors 'none'; base-uri 'none'; form-action 'self'; object-src 'none'",
    },
  },
  build: {
    outDir: "../web/equipo",
    // Fuera de sala/, Vite no vacía la carpeta si no se le dice: así no quedan archivos viejos con otro hash.
    emptyOutDir: true,
    target: "es2022",
    sourcemap: false,
    // Sin estilos ni scripts en línea: la CSP de /equipo es script-src 'self'; style-src 'self'.
    assetsInlineLimit: 0,
    // Presupuesto de peso (bloque 8, ficha §8): si un archivo pasa de 250 KB, el build avisa. Cada grupo de
    // secciones va aparte (App.tsx) y React y Base UI en los suyos, que casi no cambian entre versiones y queda en caché.
    chunkSizeWarningLimit: 250,
    rolldownOptions: {
      output: {
        codeSplitting: {
          groups: [
            { name: "react", test: /node_modules[\\/](react|react-dom|scheduler)[\\/]/ },
            { name: "base-ui", test: /node_modules[\\/](@base-ui|@floating-ui|reselect|use-sync-external-store|tabbable)[\\/]/ },
          ],
        },
      },
    },
  },
});

import {defineConfig} from "vite"
import react from "@vitejs/plugin-react"
import tailwindcss from "@tailwindcss/vite"

const server = {port: 5106, strictPort: true}

export default defineConfig({
  plugins: [react(), tailwindcss()],
  server,
  preview: server,
})

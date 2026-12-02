// document.addEventListener('DOMContentLoaded', () => {
//   const buscador = document.getElementById('buscador')

//   const filas = document.querySelectorAll('.fila-usuario')

//   if (!buscador) return

//   const normalizar = (texto) =>
//     texto
//       .toLowerCase()
//       .normalize('NFD')
//       .replace(/[\u0300-\u036f]/g, '')

//   buscador.addEventListener('input', () => {
//     const termino = normalizar(buscador.value.trim())

//     filas.forEach((fila) => {
//       const contenido = normalizar(fila.textContent)

//       fila.classList.toggle('hidden', !contenido.includes(termino))
//     })
//   })
// })

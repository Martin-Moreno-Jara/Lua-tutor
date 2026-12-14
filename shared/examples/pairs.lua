-- Recorrer un diccionario con pairs: k y v cambian en cada vuelta.
local edades = {ana = 30, luis = 25, eva = 41}
local total = 0

for nombre, edad in pairs(edades) do
  print(nombre, edad)
  total = total + edad
end

print("total", total)

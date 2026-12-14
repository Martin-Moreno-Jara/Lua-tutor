-- Retorno múltiple: una función que devuelve el mínimo y el máximo.
local function minmax(t)
  local min, max = t[1], t[1]
  for i = 2, #t do
    if t[i] < min then min = t[i] end
    if t[i] > max then max = t[i] end
  end
  return min, max
end

local lo, hi = minmax({4, 9, 2, 7})
print(lo, hi)

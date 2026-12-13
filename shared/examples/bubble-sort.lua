-- Bubble sort sobre una tabla: mira cómo cambian sus valores en el heap.
local t = {5, 3, 8, 1, 9, 2}
local n = #t

for i = 1, n - 1 do
  for j = 1, n - i do
    if t[j] > t[j + 1] then
      t[j], t[j + 1] = t[j + 1], t[j]
    end
  end
end

print(t[1], t[2], t[3], t[4], t[5], t[6])

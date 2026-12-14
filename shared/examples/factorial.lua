-- Factorial recursivo: mira cómo se apilan los frames y qué retorna cada llamada.
function fact(n)
  if n <= 1 then
    return 1
  end
  return n * fact(n - 1)
end

print(fact(4))

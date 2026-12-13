local t = {}
table.insert(t, "a")
table.insert(t, "c")
table.insert(t, 2, "b")
table.insert(t, 1, "z")
table.insert(t, #t + 1, "fin")
for i = 1, #t do print(i, t[i]) end
local n = {}
table.insert(n, 1, 10)
table.insert(n, 1, 20)
print(#n, n[1], n[2], table.insert(n, 5))

local t = {10, 20, 30, 40, 50}
print(table.remove(t))
print(table.remove(t, 1))
print(table.remove(t, 2))
print(#t, t[1], t[2], t[3])
local e = {}
print(table.remove(e), #e)
print(table.remove(t, #t + 1), #t)
while #t > 0 do print(table.remove(t)) end
print(#t)

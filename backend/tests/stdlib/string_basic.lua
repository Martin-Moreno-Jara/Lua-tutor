local s = "Hola Mundo"
print(string.len(s), #s, s:len(), string.len(""), string.len(12345))
print(string.sub(s, 1, 4), s:sub(6), s:sub(-5), s:sub(-5, -2), s:sub(3, 3))
print(s:sub(0), s:sub(5, 2) == "", s:sub(100) == "", s:sub(-100, 2), s:sub(2, 100))
print(string.upper(s), string.lower(s), ("abc"):upper(), s:lower():upper())
print(string.rep("ab", 3), string.rep("ab", 3, "-"), string.rep("x", 0) == "", string.rep("x", -2) == "", ("-"):rep(5))
print(string.upper("ñandú áé"), string.lower("ÁÉ ABC"))

# Cracking The Coding Interview
# Problem 11.2

def sort_anagrams(strings):
  return sorted(strings, key=sorted)

strs = ['god', 'asdf', 'dog', 'asfd', 'asdflkjf', 'more', 'fas']
strs_sorted = sort_anagrams(strs)
print(strs)
print(strs_sorted)
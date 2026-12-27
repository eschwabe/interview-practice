class Solution(object):
    def hIndex(self, citations):
        """
        :type citations: List[int]
        :rtype: int
        """
        citations.sort()
        for index in range(0, len(citations)):
            if citations[index] >= (len(citations)-index):
                return len(citations)-index
        return 0


if __name__ == '__main__':
    s = Solution()
    print(s.hIndex([1]))

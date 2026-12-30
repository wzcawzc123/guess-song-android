"""复算「猜年代」干扰项的相邻年代占比，核对测试断言是否合理。"""

def near_far(idx, n=6):
    near = []
    far = []
    if idx - 1 >= 0:
        near.append(idx - 1)
    if idx + 1 < n:
        near.append(idx + 1)
    if idx - 2 >= 0:
        far.append(idx - 2)
    if idx + 2 < n:
        far.append(idx + 2)
    return near, far


# 新实现：near 取 1 或 2 个（各 50%），剩下给 far
def ratio_new(idx, n=6):
    near, far = near_far(idx, n)
    total = 0.0
    for take in (1, 2):
        take = min(take, len(near))
        # 排序后取前 take 个，等价于随机取 take 个
        near_count = take
        far_count = min(3 - take, len(far))
        total += 0.5 * (near_count + 0)  # 只看相邻项数量
    return total


# 旧实现：候选按 [−1, +1, −2, +2] 顺序，取前 3
def ratio_old(idx, n=6):
    near, far = near_far(idx, n)
    cand = []
    if idx - 1 >= 0:
        cand.append(('N', idx - 1))
    if idx + 1 < n:
        cand.append(('N', idx + 1))
    if idx - 2 >= 0:
        cand.append(('F', idx - 2))
    if idx + 2 < n:
        cand.append(('F', idx + 2))
    return sum(1 for t, _ in cand[:3] if t == 'N')


print('idx  旧实现相邻数  新实现相邻数(期望)')
for i in range(6):
    print(f'{i}    {ratio_old(i)}            {ratio_new(i)}')

import statistics
old_avg = statistics.mean(ratio_old(i) for i in range(6))
new_avg = statistics.mean(ratio_new(i) for i in range(6))
print(f'\n旧平均相邻干扰数: {old_avg:.3f} / 3  → 占比 {old_avg/3:.3f}')
print(f'新平均相邻干扰数: {new_avg:.3f} / 3  → 占比 {new_avg/3:.3f}')
print(f'实测值 0.5017，与旧实现理论值 {old_avg/3:.4f} {"吻合" if abs(old_avg/3-0.5017)<0.02 else "不吻合"}')

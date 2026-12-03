<template>
  <div class="page-container">
    <h2 class="page-title">检疫规则说明（按《动物检疫管理办法》简化）</h2>

    <el-alert type="info" :closable="false" show-icon class="mb12"
      title="本系统将《动物检疫管理办法》（农业农村部令2022年第7号）及产地检疫规程中的主要业务规则简化为可执行的系统校验；具体执行以当地农业农村部门最新规定和封锁令/准入公告为准。" />

    <el-row :gutter="12">
      <el-col :xs="24" :lg="12">
        <el-card shadow="never" class="mb12">
          <template #header><b>一、申报与出证主线</b></template>
          <ol class="doc-list">
            <li>养殖户/货主出售、运输动物前向县动物卫生监督所申报出栏，登记畜种、数量、用途、产地与目的地、车辆。</li>
            <li>监督所受理后指派官方兽医到场实施产地检疫：临床检查 + 核查养殖档案、免疫与检测材料。</li>
            <li>规则引擎实时校验全部前置条件；通过后出具《动物检疫合格证明》：<b>跨省调运出具动物A，省内出具动物B</b>。</li>
            <li>检疫不合格或命中阻断规则的，不予出证并记录原因；申报可撤销，证明可作废留痕。</li>
          </ol>
        </el-card>

        <el-card shadow="never" class="mb12">
          <template #header><b>二、跨省目的地接收核验（难点 1）</b></template>
          <ol class="doc-list">
            <li>跨省申报必须填写目的地接收备案/确认号（调入地动物卫生监督机构备案、指定通道信息）。</li>
            <li>「目的地准入规则」按 省/县 × 畜种 × 用途 配置：<el-tag size="small" type="success">接收</el-tag>、<el-tag size="small" type="warning">须附加检测</el-tag>、<el-tag size="small" type="danger">不予接收</el-tag>。</li>
            <li>命中 REJECT 或备案号缺失时系统硬阻断；TEST_REQUIRED 自动叠加检测项目校验。可在「目的地准入规则」页试算。</li>
          </ol>
        </el-card>

        <el-card shadow="never" class="mb12">
          <template #header><b>三、落地报告与隔离观察（难点 2）</b></template>
          <ol class="doc-list">
            <li>跨省动物到达目的地后，接收方须在 <b>24 小时内</b>向当地动物卫生监督机构报告；系统按到达时间计算截止时刻并标记逾期。</li>
            <li>隔离观察期限按用途简化：跨省<b>种用/乳用 45 天</b>、跨省<b>继续饲养 14 天</b>；屠宰用途直接进入定点屠宰场凭证屠宰，不设隔离期。</li>
            <li>隔离期间逐次登记健康检查（体温/状况/记录），期满合格由监管方解除隔离。</li>
          </ol>
        </el-card>
      </el-col>

      <el-col :xs="24" :lg="12">
        <el-card shadow="never" class="mb12">
          <template #header><b>四、种用 / 乳用检测要求（难点 3）</b></template>
          <p class="doc-p">用途为种用、乳用时，必须关联 <b>90 天内</b>结论合格的实验室检测报告，且项目覆盖：</p>
          <el-table :data="testRows" size="small" border>
            <el-table-column prop="animal" label="畜种" width="70" />
            <el-table-column prop="items" label="必检项目（简化）" />
          </el-table>
          <p class="muted" style="margin-top:8px">报告过期、结论不合格或项目缺失均阻断出证；屠宰用途以临床检查为主，目的地另有要求的从其规则。</p>
        </el-card>

        <el-card shadow="never" class="mb12">
          <template #header><b>五、疫区 / 受威胁区封锁（难点 4）</b></template>
          <ol class="doc-list">
            <li>管控区按行政区划（县/乡镇）登记封锁令编号、病种、范围、限制方式、起止时间与针对畜种。</li>
            <li><b>疫区封锁（LOCK_ALL）</b>：封锁期内禁止范围内目标易感动物调出，所有申报硬阻断；到达计划解除时间或管理员凭解除公告手工解除后自动恢复。</li>
            <li><b>受威胁区管控（CROSS_ONLY）</b>：管控期内禁止跨省调出（阻断动物A），省内调运可出证但给出风险提示。</li>
            <li>封锁针对特定畜种时，其他畜种（如非洲猪瘟管控不限制禽）自动放行。</li>
          </ol>
        </el-card>

        <el-card shadow="never" class="mb12">
          <template #header><b>六、证明有效期按运输距离（难点 5）</b></template>
          <el-table :data="bands" size="small" border>
            <el-table-column label="运输距离" min-width="170">
              <template #default="{ row }">{{ row.minKm }} – {{ row.maxKm == null ? '以上' : row.maxKm }} km</template>
            </el-table-column>
            <el-table-column prop="validDays" label="有效期" width="90">
              <template #default="{ row }">{{ row.validDays }} 天</template>
            </el-table-column>
            <el-table-column prop="label" label="档位说明" min-width="180" />
          </el-table>
          <p class="muted" style="margin-top:8px">距离可由行政区划经纬度按大圆距离 ×1.3 估算公路里程，也可手工填写；临期 3 天在工作台预警。</p>
        </el-card>

        <el-card shadow="never" class="mb12">
          <template #header><b>七、中途换车与分批拆证（难点 6）</b></template>
          <ol class="doc-list">
            <li><b>中途换车</b>：原证继续有效，登记原车牌→新车牌、驾驶员、原因并留痕，证明详情与日志可查。</li>
            <li><b>分批拆证</b>：在原证上按批次录入数量、车牌、目的地，生成独立编号的子证（A/B 按各批次目的地重新判定、有效期按各批里程重新核定）。</li>
            <li>拆出数量合计不得超过原证可拆余量（原数量 − 已拆数量）；累计拆满后原证状态变为「已全部分拆」，停止凭原证承运；部分拆出为「部分拆分」。</li>
            <li>子证可继续换车/拆证（以直接父证操作），全链路通过父证关系与操作日志追溯。</li>
          </ol>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import http from '../api/http'

const bands = ref([])
const testRows = ref([])

onMounted(async () => {
  const meta = await http.get('/meta/options')
  bands.value = meta.validityBands || []
  testRows.value = (meta.animalTypes || []).map((a) => ({ animal: a.label, items: a.requiredItems.join('、') }))
})
</script>

<style scoped>
.mb12 { margin-bottom: 12px; }
.doc-list { margin: 0; padding-left: 20px; line-height: 1.9; font-size: 13.5px; color: #33433b; }
.doc-p { font-size: 13.5px; color: #33433b; }
</style>

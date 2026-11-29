import * as echarts from 'echarts/core'
import { BarChart, LineChart, PieChart, TreemapChart } from 'echarts/charts'
import {
  GridComponent,
  LegendComponent,
  TitleComponent,
  TooltipComponent
} from 'echarts/components'
import { CanvasRenderer } from 'echarts/renderers'
import 'echarts-wordcloud'

// 按需引入，避免整包引入 echarts
echarts.use([
  BarChart,
  LineChart,
  PieChart,
  TreemapChart,
  GridComponent,
  LegendComponent,
  TitleComponent,
  TooltipComponent,
  CanvasRenderer
])

export const COLORS = ['#2E5C9A', '#3E8E7E', '#C58B3A', '#8A5A9E', '#B5544C', '#4D7EA8', '#6B8E23']
export default echarts

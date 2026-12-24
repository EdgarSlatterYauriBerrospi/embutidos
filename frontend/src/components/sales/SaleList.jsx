import { useEffect, useState } from 'react'
import SaleCard from './SaleCard.jsx'
import { createEmployeeSaleSequence } from '../../utils/saleRules.js'
import { getAllProducts } from '../../services/productService.js'
import { getAllUsers } from '../../services/userService.js'

function indexById(items) {
  return new Map(items.map(item => [String(item.id), item]))
}

export default function SaleList({ sales, user }) {
  const [products, setProducts] = useState(new Map())
  const [sellers, setSellers] = useState(new Map())
  const employeeSequence = user?.role === 'EMPLOYEE'
    ? createEmployeeSaleSequence(sales, user.userId)
    : null
  const needsCatalog = sales.some(sale => sale.lines?.length)
  const needsSellers = user?.role === 'ADMIN' && sales.some(sale => sale.userId !== user.userId)

  useEffect(() => {
    let active = true
    // Optional lookups must never block access to the sales history.
    function load(request, update) {
      request().then(items => {
        if (active) update(indexById(items))
      }).catch(() => { /* Cards retain their icon and salesperson ID fallbacks. */ })
    }
    if (needsCatalog) load(getAllProducts, setProducts)
    if (needsSellers) load(getAllUsers, setSellers)
    return () => { active = false }
  }, [needsCatalog, needsSellers])

  return <ul className="grid grid-cols-1 gap-3 md:grid-cols-2 xl:grid-cols-3">
    {sales.map(sale => <li key={sale.id}>
      <SaleCard sale={sale} user={user} employeeNumber={employeeSequence?.get(String(sale.id))}
        products={products} seller={sellers.get(String(sale.userId))?.name} />
    </li>)}
  </ul>
}

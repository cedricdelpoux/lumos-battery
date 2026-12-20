import {cn} from "../utils/tailwind.js"

export function Card({className, ...props}) {
  return (
    <div
      className={cn(
        "rounded-lg bg-card text-card-foreground shadow-md",
        className
      )}
      {...props}
    />
  )
}
